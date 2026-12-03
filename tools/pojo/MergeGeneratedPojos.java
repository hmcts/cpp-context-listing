import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Keeps ONE copy of every generated POJO, in one module, and makes the generated framework adapter classes
 * Jakarta (doc/DESIGN.md §12.2, D32). Run by tools/pojo/regenerate-generated-sources.sh; needs only a JDK (17+):
 * a single-file program, run without compiling.
 *
 * <p><b>Merge.</b> The Justice pojo-generation-plugin runs per Maven module, so every module whose schemas $ref the
 * shared core-domain schemas gets its own copy of the same classes (uk.gov.justice.core.courts.*, ...). All of them
 * end up in one Spring Boot jar, where only one copy per class name is loaded. This moves every POJO of the given
 * modules into the --into module, so the build compiles against exactly what runs. For each class path found in
 * more than one module:
 * <ul>
 *     <li>the copy of the module listed FIRST wins (precedence = the order the modules are given);</li>
 *     <li>copies that differ only in serialVersionUID count as the same class;</li>
 *     <li>copies that differ otherwise must be listed in {@link #CONFLICTS}, which records the decision for each. An
 *     unlisted difference stops the tool: a schema change has made two modules generate different shapes, which
 *     needs a decision before one of them is dropped.</li>
 * </ul>
 * A POJO is every generated .java file outside uk/gov/justice/api/ (the framework adapter classes -- remote REST
 * clients and action mappers -- stay in their own modules).
 *
 * <p>The generator also puts a type defined inside a shared schema into the package of whichever schema pulled it
 * in, so one class can come out in several packages. The copies listed in {@link #UNUSED_DUPLICATES} are then
 * dropped. The tool stops if a listed class has no identical copy (same simple name, same source apart from
 * package names) that is kept, is used by a kept POJO, or has @Event. Use by hand-written code is caught by the
 * compile.
 *
 * <p><b>Adapters.</b> In the generated adapter classes (uk/gov/justice/api/** of the --adapters modules), the
 * Jakarta EE packages are renamed (javax.inject -> jakarta.inject, javax.ws.rs -> jakarta.ws.rs, ...), the same
 * rename the migration applied to the rest of the code (doc/DESIGN.md §13). Their framework imports stay as they are:
 * framework/cp-framework-compat keeps the original packages (D26). The tool stops if one of them uses CDI or EJB
 * (javax.enterprise, javax.ejb), which Spring does not honour: that needs a decision by hand.
 *
 * <p>Usage, from the repository root:
 * {@code java tools/pojo/MergeGeneratedPojos.java --into <module> <module>... --adapters <module>...}
 * <br>POJO modules in precedence order; afterwards --into holds all the POJOs and the others none.
 */
public class MergeGeneratedPojos {

    static final String GENERATED = "src/generated/java";
    static final Pattern SERIAL = Pattern.compile("serialVersionUID = -?\\d+L");

    // CONFLICTS: generated POJOs that two modules generated with different shapes (doc/DESIGN.md §12.2, D32).
    // This tool keeps ONE copy of each class: the copy of the first module in its precedence order
    // (listing-command-api, listing-command-handler, listing-event-processor, listing-domain-event), which is the
    // copy the Spring Boot jar loaded before the copies were merged -- so the running service did not change.
    // A class whose copies differ and is not listed here stops the tool: decide it, then add it.
    // Checked 2026-12-01: no hand-written code calls a member that exists only in a dropped copy (bytecode check
    // of the built jar), and everything compiles against the kept copies.
    static final Set<String> CONFLICTS = Set.of(
            // Same fields; the nested type is generated into uk.gov.justice.listing.courts by the command modules and into
            // uk.gov.justice.listing.events by the event modules. The two types have the same values/fields, so the JSON
            // is the same. Kept: the command modules' copy.
            "uk.gov.justice.core.courts.ApprovalRequest",
            "uk.gov.justice.core.courts.AttendanceDay",
            "uk.gov.justice.core.courts.Attendant",
            "uk.gov.justice.core.courts.CourtOrder",
            "uk.gov.justice.core.courts.DeletedJudicialResults",
            "uk.gov.justice.core.courts.InterpreterIntermediary",
            "uk.gov.justice.core.courts.PersonDefendant",

            // The command modules' copy also has courtApplicationPartyType, summonsApprovedOutcome and summonsRequired;
            // the event modules' copy lacks them. Kept: the command modules' copy (a superset).
            "uk.gov.justice.core.courts.CourtApplicationPartyListingNeeds",

            // listing-command-api's copy has no hearingId / noteId; the handler's has. No code uses the handler's extra
            // members. Kept: listing-command-api's.
            "uk.gov.justice.listing.commands.DeleteHearing",
            "uk.gov.justice.listing.commands.DeleteListingNote",
            "uk.gov.justice.listing.commands.EditListingNote",

            // Same fields; only listing-event-processor's copy carries @Event("..."). Kept: the command modules' copy.
            "uk.gov.justice.listing.courts.AddCasesToHearing",
            "uk.gov.justice.listing.courts.CaseOrApplicationEjected",
            "uk.gov.justice.listing.courts.UpdateHearingForListingEnriched",
            "uk.gov.justice.listing.courts.UpdateHearingToCaseCommand",

            // listing-command-handler's copy also has address and nationalityDescription. Kept: the handler's (a superset).
            "uk.gov.justice.listing.courts.Defendant",

            // Two different classes under one name: listing-command-api's (the API request shape: String ids, room
            // number, session, ...) and listing-command-handler's (UUID ids, durationMinutes). Kept: listing-command-api's.
            "uk.gov.justice.listing.courts.NonDefaultDays",
            "uk.gov.justice.listing.courts.UpdateHearingsForListing",
            "uk.gov.justice.listing.courts.UpdateHearingsForListingEnriched",

            // listing-event-processor's copy also has isGroupProceedings. Kept: the processor's (a superset).
            "uk.gov.justice.listing.events.AllocatedHearingUpdatedForListingV2"
    );

    // UNUSED_DUPLICATES: generated POJOs this tool drops. Each class listed below:
    //   - has an identical copy that is kept: same simple name, same source apart from package names;
    //   - is used by no kept POJO; the tool checks both and stops otherwise;
    //   - is used by no hand-written code (the build would not compile otherwise) and has no @Event, so the framework
    //     cannot pick it up by event name. Payload classes are loaded from handler signatures (Envelope<X>), which
    //     name a class in source.
    // Most were used only by copies D32 dropped (e.g. the hearing.courts and listing.events copies of
    // DeletedJudicialResults used their own ApplicationCaseResults; the kept core.courts copy uses listing.courts').
    // Checked 2026-12-01 by a whole-repo source scan (imports, same-package names, fully qualified names, non-Java
    // files), compile, unit tests and the docker ITs.
    static final Set<String> UNUSED_DUPLICATES = Set.of(
            // Kept: uk.gov.justice.listing.courts.<Name>
            "uk.gov.justice.hearing.courts.ApplicationCaseResults",
            "uk.gov.justice.listing.events.ApplicationCaseResults",
            "uk.gov.justice.hearing.courts.ApplicationCourtOrderResults",
            "uk.gov.justice.listing.events.ApplicationCourtOrderResults",
            "uk.gov.justice.hearing.courts.ApplicationResults",
            "uk.gov.justice.listing.events.ApplicationResults",
            "uk.gov.justice.hearing.courts.ApprovalType",
            "uk.gov.justice.listing.events.ApprovalType",
            "uk.gov.justice.hearing.courts.AttendanceType",
            "uk.gov.justice.listing.events.AttendanceType",
            "uk.gov.justice.hearing.courts.AttendantType",
            "uk.gov.justice.listing.events.AttendantType",
            "uk.gov.justice.hearing.courts.JudicialChildResults",
            "uk.gov.justice.listing.events.JudicialChildResults",
            "uk.gov.justice.progression.courts.JudicialChildResults",
            "uk.gov.justice.hearing.courts.ProsecutionCaseResults",
            "uk.gov.justice.listing.events.ProsecutionCaseResults",
            "uk.gov.justice.hearing.courts.Role",
            "uk.gov.justice.listing.events.Role",

            // Kept: uk.gov.justice.core.courts.CustodialEstablishment (and listing.courts', which is in use)
            "uk.gov.justice.hearing.courts.CustodialEstablishment",
            "uk.gov.justice.listing.command.CustodialEstablishment",
            "uk.gov.justice.listing.commands.CustodialEstablishment",
            "uk.gov.justice.listing.courts.events.CustodialEstablishment",
            "uk.gov.justice.listing.events.CustodialEstablishment",
            "uk.gov.justice.progression.courts.CustodialEstablishment",
            "uk.gov.moj.cpp.progression.events.CustodialEstablishment"
    );

    /** The Jakarta EE renames, as the migration applied them to the rest of the code (doc/DESIGN.md §13). */
    static final String[][] JAKARTA = {
            {"\\bjavax\\.inject\\.", "jakarta.inject."},
            {"\\bjavax\\.ws\\.rs\\b", "jakarta.ws.rs"},
            {"\\bjavax\\.json\\b", "jakarta.json"},
            {"\\bjavax\\.persistence\\b", "jakarta.persistence"},
            {"\\bjavax\\.validation\\b", "jakarta.validation"},
            {"\\bjavax\\.xml\\.bind\\b", "jakarta.xml.bind"},
            {"\\bjavax\\.annotation\\.Priority\\b", "jakarta.annotation.Priority"},
            {"\\bjavax\\.annotation\\.(PostConstruct|PreDestroy)\\b", "jakarta.annotation.$1"},
            {"\\bjavax\\.transaction\\.Transactional\\b", "jakarta.transaction.Transactional"}
    };
    static final Pattern CDI_OR_EJB = Pattern.compile("\\bjavax\\.(enterprise|ejb)\\.");

    record Copy(String module, String text) {
    }

    public static void main(final String[] args) throws IOException {
        final int adaptersAt = List.of(args).indexOf("--adapters");
        if (args.length < 3 || !"--into".equals(args[0]) || adaptersAt < 0) {
            System.err.println("usage: java tools/pojo/MergeGeneratedPojos.java --into <module> <module>... --adapters <module>...");
            System.exit(2);
        }
        final String into = args[1];
        final List<String> modules = new ArrayList<>(List.of(args).subList(2, adaptersAt));
        if (!modules.contains(into)) {
            modules.add(into);
        }
        if (merge(into, modules) != 0) {
            System.exit(1);
        }
        System.exit(jakartaAdapters(List.of(args).subList(adaptersAt + 1, args.length)));
    }

    static int merge(final String into, final List<String> modules) throws IOException {
        final Map<String, List<Copy>> copies = new LinkedHashMap<>();   // class path -> copies in precedence order
        for (final String module : modules) {
            for (final Path file : javaFiles(Path.of(module, GENERATED))) {
                final String rel = rel(module, file);
                if (isPojo(rel)) {
                    copies.computeIfAbsent(rel, k -> new ArrayList<>()).add(new Copy(module, Files.readString(file)));
                }
            }
        }
        final List<String> problems = new ArrayList<>();
        final Map<String, Copy> kept = new LinkedHashMap<>();
        for (final Map.Entry<String, List<Copy>> entry : copies.entrySet()) {
            final List<Copy> versions = entry.getValue();
            final String fqn = fqn(entry.getKey());
            final boolean differs = versions.stream().skip(1).anyMatch(copy -> !same(versions.get(0).text(), copy.text()));
            if (differs && !CONFLICTS.contains(fqn)) {
                problems.add("DIFFERENT SHAPES, not in CONFLICTS: " + fqn + "  (" + versions.stream().map(Copy::module)
                        .collect(Collectors.joining(", ")) + "; " + versions.get(0).module() + " would win)");
            }
            if (versions.size() > 1 && !differs && CONFLICTS.contains(fqn)) {
                problems.add("listed in CONFLICTS but the copies no longer differ: " + fqn);
            }
            kept.put(entry.getKey(), versions.get(0));
        }
        if (problems.isEmpty()) {
            dropUnusedDuplicates(kept).forEach(problem -> problems.add("UNUSED_DUPLICATES: " + problem));
        }
        if (!problems.isEmpty()) {
            problems.forEach(System.out::println);
            System.out.println("Nothing changed. Decide each class above and update the lists, then re-run.");
            return 1;
        }

        for (final String module : modules) {             // remove every POJO, then write the kept ones into <into>
            final Path root = Path.of(module, GENERATED);
            for (final Path file : javaFiles(root)) {
                if (isPojo(rel(module, file))) {
                    Files.delete(file);
                }
            }
            if (Files.isDirectory(root)) {
                try (Stream<Path> dirs = Files.walk(root)) {
                    for (final Path dir : dirs.filter(d -> !d.equals(root) && Files.isDirectory(d))
                            .sorted(Comparator.comparingInt(Path::getNameCount).reversed()).toList()) {
                        try (Stream<Path> children = Files.list(dir)) {
                            if (children.findAny().isEmpty()) {
                                Files.delete(dir);
                            }
                        }
                    }
                }
            }
        }
        for (final Map.Entry<String, Copy> entry : kept.entrySet()) {
            final Path target = Path.of(into, GENERATED, entry.getKey());
            Files.createDirectories(target.getParent());
            Files.writeString(target, entry.getValue().text());
        }

        final long duplicated = copies.values().stream().filter(v -> v.size() > 1).count();
        final int dropped = copies.values().stream().mapToInt(v -> v.size() - 1).sum();
        System.out.println(kept.size() + " POJOs now in " + into + "/" + GENERATED + "; " + duplicated + " had copies in more than one "
                + "module (" + dropped + " copies dropped); " + (copies.size() - kept.size()) + " unused duplicates dropped (UNUSED_DUPLICATES)");
        for (final String module : modules) {
            System.out.println("  " + module + ": " + kept.values().stream().filter(c -> c.module().equals(module)).count() + " kept from here");
        }
        return 0;
    }

    /** Removes the UNUSED_DUPLICATES from kept; returns the problems found (nothing removed if any). A listed class
     * that is not there (already dropped by an earlier run) is skipped. */
    static List<String> dropUnusedDuplicates(final Map<String, Copy> kept) {
        final Map<String, String> relOf = new LinkedHashMap<>();
        kept.keySet().forEach(rel -> relOf.put(fqn(rel), rel));
        final Set<String> packages = relOf.keySet().stream().map(f -> f.substring(0, f.lastIndexOf('.'))).collect(Collectors.toSet());
        final Map<String, String> remaining = new LinkedHashMap<>();   // fqn -> text, the classes that stay
        relOf.forEach((fqn, rel) -> {
            if (!UNUSED_DUPLICATES.contains(fqn)) {
                remaining.put(fqn, kept.get(rel).text());
            }
        });
        final List<String> problems = new ArrayList<>();
        for (final String fqn : new TreeSet<>(UNUSED_DUPLICATES)) {
            if (!relOf.containsKey(fqn)) {
                continue;
            }
            final String text = kept.get(relOf.get(fqn)).text();
            final String name = fqn.substring(fqn.lastIndexOf('.') + 1);
            final String normalised = withoutPackages(text, packages);
            final boolean twin = remaining.entrySet().stream().anyMatch(e -> e.getKey().endsWith("." + name)
                    && withoutPackages(e.getValue(), packages).equals(normalised));
            final List<String> users = remaining.entrySet().stream().filter(e -> uses(e.getValue(), fqn)).map(Map.Entry::getKey).sorted().toList();
            if (!twin) {
                problems.add(fqn + ": no identical copy is kept");
            }
            if (!users.isEmpty()) {
                problems.add(fqn + ": used by " + String.join(", ", users));
            }
            if (text.contains("@Event(")) {
                problems.add(fqn + ": has @Event");
            }
        }
        if (problems.isEmpty()) {
            UNUSED_DUPLICATES.stream().filter(relOf::containsKey).forEach(fqn -> kept.remove(relOf.get(fqn)));
        }
        return problems;
    }

    /** Applies the Jakarta renames to the generated adapter classes; 1, changing nothing, if one uses CDI or EJB. */
    static int jakartaAdapters(final List<String> modules) throws IOException {
        final Map<Path, String> updates = new LinkedHashMap<>();
        final List<String> problems = new ArrayList<>();
        for (final String module : modules) {
            for (final Path file : javaFiles(Path.of(module, GENERATED, "uk/gov/justice/api"))) {
                final String text = Files.readString(file);
                String updated = text;
                for (final String[] rule : JAKARTA) {
                    updated = Pattern.compile(rule[0], Pattern.MULTILINE).matcher(updated).replaceAll(rule[1]);
                }
                if (CDI_OR_EJB.matcher(updated).find()) {
                    problems.add(file + ": uses CDI or EJB (javax.enterprise / javax.ejb), which Spring does not honour");
                }
                if (!updated.equals(text)) {
                    updates.put(file, updated);
                }
            }
        }
        if (!problems.isEmpty()) {
            problems.forEach(System.out::println);
            System.out.println("Adapter classes not changed. Handle the classes above by hand, then re-run.");
            return 1;
        }
        for (final Map.Entry<Path, String> update : updates.entrySet()) {
            Files.writeString(update.getKey(), update.getValue());
        }
        System.out.println("adapter classes: " + updates.size() + " made Jakarta");
        return 0;
    }

    static boolean isPojo(final String rel) {
        return !rel.startsWith("uk/gov/justice/api/");
    }

    static boolean same(final String a, final String b) {
        return SERIAL.matcher(a).replaceAll("serialVersionUID").equals(SERIAL.matcher(b).replaceAll("serialVersionUID"));
    }

    /** The source without its package and import lines, every package-qualified name made simple. */
    static String withoutPackages(final String text, final Set<String> packages) {
        String result = Pattern.compile("^(package|import) [\\w.]+;\\n", Pattern.MULTILINE).matcher(text).replaceAll("");
        for (final String pkg : packages.stream().sorted(Comparator.comparingInt(String::length).reversed()).toList()) {
            result = Pattern.compile("\\b" + Pattern.quote(pkg) + "\\.(?=[A-Z])").matcher(result).replaceAll("");
        }
        return SERIAL.matcher(result).replaceAll("serialVersionUID");
    }

    /** Whether a class's source refers to fqn: by import, fully qualified, or by simple name in its own package. */
    static boolean uses(final String text, final String fqn) {
        final String pkg = fqn.substring(0, fqn.lastIndexOf('.'));
        final String name = fqn.substring(fqn.lastIndexOf('.') + 1);
        if (Pattern.compile("\\b" + Pattern.quote(fqn) + "\\b").matcher(text).find()) {
            return true;
        }
        final Matcher own = Pattern.compile("^package ([\\w.]+);", Pattern.MULTILINE).matcher(text);
        final String body = Pattern.compile("^(package|import) .*$", Pattern.MULTILINE).matcher(text).replaceAll("");
        return own.find() && own.group(1).equals(pkg) && Pattern.compile("\\b" + name + "\\b").matcher(body).find();
    }

    static List<Path> javaFiles(final Path root) throws IOException {
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(f -> f.toString().endsWith(".java") && Files.isRegularFile(f)).sorted().toList();
        }
    }

    static String rel(final String module, final Path file) {
        return Path.of(module, GENERATED).relativize(file).toString().replace('\\', '/');
    }

    static String fqn(final String rel) {
        return rel.substring(0, rel.length() - ".java".length()).replace('/', '.');
    }
}
