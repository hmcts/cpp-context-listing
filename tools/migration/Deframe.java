import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The migration's mechanical de-framing, in place (doc/DESIGN.md §13): the rules the WildFly code was moved to Spring
 * Boot with, for files brought over from the WildFly branch later. A single-file Java program the JDK runs without
 * compiling. ONE rule set, applied to every .java file under the given directories (or to the given files), so the
 * resulting diff is reviewable by rule:
 * <ul>
 *     <li>imports of the framework classes ported to framework/cp-framework-compat: unchanged (it keeps the framework's
 *     original package names, D26);</li>
 *     <li>framework {@code @Inject @Value(key = "k", defaultValue = "d")} -> Spring {@code @Value("${k:d}")};</li>
 *     <li>javax -> jakarta for the Jakarta EE APIs that were renamed: javax.json, javax.ws.rs, javax.persistence,
 *     javax.validation, javax.xml.bind, javax.inject, javax.annotation.{Priority,PostConstruct,PreDestroy},
 *     javax.transaction.Transactional (javax.sql is the JDK, not Jakarta EE, and is never touched);</li>
 *     <li>CDI -> Spring: {@code @ApplicationScoped} -> {@code @Component} (a Spring singleton); EJB {@code @Stateless}
 *     -> {@code @Component @Transactional};</li>
 *     <li>DeltaSpike Data -> Spring Data JPA: {@code @Repository}/{@code @Query}/{@code @Modifying} imports,
 *     {@code @QueryParam} -> {@code @Param}, {@code isNative = true} -> {@code nativeQuery = true},
 *     {@code EntityRepository} -> listing's same-name interface;</li>
 *     <li>JUnit 4 -> 5, only in DeltaSpike CdiTestRunner tests: {@code @Test/@Before/@After/@Ignore}; the CdiTestRunner is
 *     dropped and {@code BaseTransactionalTest} -> listing's same-name {@code @DataJpaTest} base (other JUnit 4
 *     tests run on the vintage engine).</li>
 * </ul>
 * uk.gov.justice.domain.* (framework-api-domain, copied verbatim with the same package), generated sources, build
 * output and framework/cp-framework-compat are left alone. Anything the rules cannot handle -- the real framework
 * APIs (JsonEnvelope, @Handles, Sender, ...) -- is not touched; it is listed so it can be migrated by hand.
 * <p>Usage, from the repository root: {@code java tools/migration/Deframe.java <module-dir or file> [...]}
 */
public class Deframe {

    record Rule(Pattern pattern, String replacement) {
        static Rule of(final String regex, final String replacement) {
            return new Rule(Pattern.compile(regex, Pattern.MULTILINE), replacement);
        }

        String apply(final String text) {
            return pattern.matcher(text).replaceAll(replacement);
        }
    }

    static final List<Rule> RULES = List.of(
            Rule.of("^import uk\\.gov\\.justice\\.services\\.test\\.utils\\.persistence\\.BaseTransactionalTest;",
                    "import uk.gov.moj.cpp.listing.persistence.BaseTransactionalTest;"),
            Rule.of("\\bjavax\\.json\\b", "jakarta.json"),
            Rule.of("\\bjavax\\.ws\\.rs\\b", "jakarta.ws.rs"),
            Rule.of("\\bjavax\\.persistence\\b", "jakarta.persistence"),
            Rule.of("\\bjavax\\.validation\\b", "jakarta.validation"),
            Rule.of("\\bjavax\\.xml\\.bind\\b", "jakarta.xml.bind"),
            Rule.of("\\bjavax\\.annotation\\.Priority\\b", "jakarta.annotation.Priority"),
            Rule.of("\\bjavax\\.transaction\\.Transactional\\b", "jakarta.transaction.Transactional"),
            Rule.of("\\bjavax\\.inject\\.", "jakarta.inject."),
            Rule.of("\\bjavax\\.annotation\\.(PostConstruct|PreDestroy)\\b", "jakarta.annotation.$1"),
            // framework @Value (a CDI qualifier, JNDI-backed) -> Spring @Value on the same key and default. The key is
            // unchanged; Spring relaxed binding also reads it from the environment (COURTSCHEDULER_BASE_URL).
            Rule.of("^import uk\\.gov\\.justice\\.services\\.common\\.configuration\\.Value;",
                    "import org.springframework.beans.factory.annotation.Value;"),
            Rule.of("^(\\s*)@Inject\\s*\\n\\s*@Value\\(key\\s*=\\s*\"([^\"]+)\",\\s*defaultValue\\s*=\\s*\"([^\"]*)\"\\)",
                    "$1@Value(\"\\${$2:$3}\")"),
            // CDI -> Spring: an @ApplicationScoped bean is a Spring singleton @Component
            Rule.of("^import javax\\.enterprise\\.context\\.ApplicationScoped;", "import org.springframework.stereotype.Component;"),
            Rule.of("^@ApplicationScoped\\b", "@Component"),
            // one class imports JSF's @ApplicationScoped by mistake; under CDI it was a plain bean
            Rule.of("^import javax\\.faces\\.bean\\.ApplicationScoped;", "import org.springframework.stereotype.Component;"),
            // EJB @Stateless: a pooled bean whose every public method runs in a container transaction (CMT, REQUIRED).
            // Spring equivalent: a singleton @Component with class-level @Transactional (REQUIRED).
            Rule.of("^import javax\\.ejb\\.Stateless;", "import org.springframework.stereotype.Component;\nimport jakarta.transaction.Transactional;"),
            Rule.of("^@Stateless\\b", "@Component\n@Transactional"),
            // a constant taken from Drools by an IDE auto-import; commons-lang3's is the same "" (Drools is not a dependency)
            Rule.of("\\borg\\.drools\\.core\\.util\\.StringUtils\\.EMPTY\\b", "org.apache.commons.lang3.StringUtils.EMPTY"),
            // DeltaSpike Data -> Spring Data JPA (declarative, same shape)
            Rule.of("^import org\\.apache\\.deltaspike\\.data\\.api\\.Repository;", "import org.springframework.stereotype.Repository;"),
            Rule.of("^import org\\.apache\\.deltaspike\\.data\\.api\\.Query;", "import org.springframework.data.jpa.repository.Query;"),
            Rule.of("^import org\\.apache\\.deltaspike\\.data\\.api\\.Modifying;", "import org.springframework.data.jpa.repository.Modifying;"),
            Rule.of("^import org\\.apache\\.deltaspike\\.data\\.api\\.QueryParam;", "import org.springframework.data.repository.query.Param;"),
            Rule.of("\\bisNative\\s*=\\s*true\\b", "nativeQuery = true"),
            // DeltaSpike's JPA @Transactional -> the JTA one, which Spring honours like its own
            Rule.of("^import org\\.apache\\.deltaspike\\.jpa\\.api\\.transaction\\.Transactional;", "import jakarta.transaction.Transactional;"),
            Rule.of("^import org\\.apache\\.deltaspike\\.data\\.api\\.EntityRepository;",
                    "import uk.gov.moj.cpp.listing.persistence.repository.EntityRepository;"));

    /** Rules applied only when the ORIGINAL file has the trigger import: DeltaSpike's @QueryParam only (JAX-RS @QueryParam
     * in listing-query-api's resources is left alone). */
    static final Map<Pattern, List<Rule>> IF_ORIGINAL_IMPORTS = Map.of(
            Pattern.compile("^import org\\.apache\\.deltaspike\\.data\\.api\\.QueryParam;", Pattern.MULTILINE),
            List.of(Rule.of("@QueryParam\\(", "@Param(")));

    /** JUnit 4 -> 5, applied ONLY to DeltaSpike CdiTestRunner tests (the same-name BaseTransactionalTest is a Spring
     * @DataJpaTest, a JUnit 5 extension), and within them only for the JUnit 4 annotations they import. In order. */
    static final List<Map.Entry<Pattern, List<Rule>>> CONDITIONAL_RULES = List.of(
            Map.entry(Pattern.compile("^import org\\.junit\\.Test;", Pattern.MULTILINE),
                    List.of(Rule.of("^import org\\.junit\\.Test;", "import org.junit.jupiter.api.Test;"))),
            Map.entry(Pattern.compile("^import org\\.junit\\.Before;", Pattern.MULTILINE),
                    List.of(Rule.of("^import org\\.junit\\.Before;", "import org.junit.jupiter.api.BeforeEach;"),
                            Rule.of("^(\\s*)@Before\\b(?!Each|All)", "$1@BeforeEach"))),
            Map.entry(Pattern.compile("^import org\\.junit\\.After;", Pattern.MULTILINE),
                    List.of(Rule.of("^import org\\.junit\\.After;", "import org.junit.jupiter.api.AfterEach;"),
                            Rule.of("^(\\s*)@After\\b(?!Each|All)", "$1@AfterEach"))),
            Map.entry(Pattern.compile("^import org\\.junit\\.Ignore;", Pattern.MULTILINE),
                    List.of(Rule.of("^import org\\.junit\\.Ignore;", "import org.junit.jupiter.api.Disabled;"),
                            Rule.of("^(\\s*)@Ignore\\b", "$1@Disabled"))),
            Map.entry(Pattern.compile("^import org\\.apache\\.deltaspike\\.testcontrol\\.api\\.junit\\.CdiTestRunner;", Pattern.MULTILINE),
                    List.of(Rule.of("^import org\\.apache\\.deltaspike\\.testcontrol\\.api\\.junit\\.CdiTestRunner;\\n", ""),
                            Rule.of("^import org\\.junit\\.runner\\.RunWith;\\n", ""),
                            Rule.of("^@RunWith\\(CdiTestRunner\\.class\\)\\n", ""))));

    static final String FW_COMPONENT = "import uk.gov.justice.services.core.annotation.Component;";
    static final String SPRING_COMPONENT = "import org.springframework.stereotype.Component;";

    /** Imports the rules leave behind: framework, DeltaSpike and Jakarta-EE javax APIs (not the JDK's javax packages). */
    static final Pattern LEFTOVER = Pattern.compile("^import (?:static )?((?:javax\\.(?!sql\\.|xml\\.(?:XMLConstants|parsers\\.|transform\\."
            + "|xpath\\.|datatype\\.|namespace\\.|stream\\.|validation\\.)|naming\\.|crypto\\.|net\\.|security\\.|management\\."
            + "|annotation\\.(?:Nullable|Nonnull|CheckForNull)\\b)|uk\\.gov\\.justice\\.services\\.|org\\.apache\\.deltaspike\\.)[\\w.]+)",
            Pattern.MULTILINE);

    static final List<String> SKIPPED = List.of("/src/generated/", "/build/", "/target/", "/framework/cp-framework-compat/", "/uk/gov/justice/domain/");

    public static void main(final String[] args) throws IOException {
        if (args.length == 0) {
            System.err.println("usage: java tools/migration/Deframe.java <module-dir or file> [...]");
            System.exit(2);
        }
        int changed = 0;
        final Map<String, List<String>> leftovers = new TreeMap<>();
        for (final String arg : args) {
            for (final Path file : javaFiles(Path.of(arg))) {
                final String path = file.toAbsolutePath().toString().replace('\\', '/');
                if (SKIPPED.stream().anyMatch(path::contains)) {
                    continue;
                }
                // as text, with universal newlines (a CRLF file is written back with LF only if a rule changed it)
                final String text = Files.readString(file).replace("\r\n", "\n").replace('\r', '\n');
                final String updated = deframe(text);
                if (!updated.equals(text)) {
                    Files.writeString(file, updated);
                    changed++;
                }
                final Matcher leftover = LEFTOVER.matcher(updated);
                while (leftover.find()) {
                    leftovers.computeIfAbsent(leftover.group(1), k -> new ArrayList<>()).add(file.toString());
                }
            }
        }
        System.out.println("rewrote " + changed + " files");
        if (!leftovers.isEmpty()) {
            System.out.println("not handled by the rule (framework APIs to migrate by hand):");
            leftovers.forEach((imp, files) -> System.out.println("  " + imp + "  (" + files.size() + " files)"));
        }
    }

    static String deframe(final String text) {
        String updated = text;
        for (final Rule rule : RULES) {
            updated = rule.apply(updated);
        }
        for (final Map.Entry<Pattern, List<Rule>> trigger : IF_ORIGINAL_IMPORTS.entrySet()) {
            if (trigger.getKey().matcher(text).find()) {
                for (final Rule rule : trigger.getValue()) {
                    updated = rule.apply(updated);
                }
            }
        }
        if (updated.contains("CdiTestRunner")) {
            for (final Map.Entry<Pattern, List<Rule>> trigger : CONDITIONAL_RULES) {
                if (trigger.getKey().matcher(updated).find()) {
                    for (final Rule rule : trigger.getValue()) {
                        updated = rule.apply(updated);
                    }
                }
            }
        }
        // a class that also imports the framework's Component (for @Adapter(Component.QUERY_API)) gets Spring's
        // @Component fully qualified instead of imported, so the two do not clash
        if (updated.contains(FW_COMPONENT) && updated.contains(SPRING_COMPONENT)) {
            updated = updated.replace(SPRING_COMPONENT + "\n", "");
            updated = Pattern.compile("^@Component\\b", Pattern.MULTILINE).matcher(updated).replaceAll("@org.springframework.stereotype.Component");
        }
        return updated;
    }

    static List<Path> javaFiles(final Path root) throws IOException {
        if (Files.isRegularFile(root)) {
            return root.toString().endsWith(".java") ? List.of(root) : List.of();
        }
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(f -> f.toString().endsWith(".java") && Files.isRegularFile(f)).sorted().toList();
        }
    }
}
