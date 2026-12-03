import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Event JSON fidelity harness (migration evidence for the MI and public-event contracts).
 *
 * Runs ONE source file on two stacks and writes what each produces, so the outputs can be diffed:
 *   legacy: Java 17, Jackson 2.12.7, the framework's uk.gov.justice...ObjectMapperProducer,
 *           GlassFish javax.json — i.e. what WildFly listing does today;
 *   boot:   Java 25, Jackson 2.21 (Spring Boot 4.1), the ported ObjectMapperProducer, Parsson
 *           jakarta.json — what the Spring Boot listing will do.
 *
 * For each example payload whose file name is an event name with a generated class:
 *   payload -> readValue(event class) -> writeValueAsString            => <event>.direct.json
 *   ... -> readValue(JsonObject) -> JsonObject.toString()                => <event>.jsonobject.json
 * The second is the path the framework takes to the event store and JMS (ObjectToJsonObjectConverter
 * then the JSON-P provider's serialisation), so it is the one MI and other contexts actually receive.
 *
 * args: <ObjectMapperProducer FQCN> <JsonObject FQCN> <index file: eventName\tclassFqcn> <outDir> <exampleDir>...
 */
public final class EventJsonFidelity {

    public static void main(final String[] args) throws Exception {
        final Object producer = Class.forName(args[0]).getDeclaredConstructor().newInstance();
        final ObjectMapper mapper = (ObjectMapper) producer.getClass().getMethod("objectMapper").invoke(producer);
        final Class<?> jsonObjectClass = Class.forName(args[1]);
        final Map<String, String> index = new LinkedHashMap<>();
        for (final String line : Files.readAllLines(Path.of(args[2]))) {
            final String[] kv = line.split("\t");
            if (kv.length == 2) {
                index.put(kv[0], kv[1]);
            }
        }
        final Path out = Path.of(args[3]);
        Files.createDirectories(out);
        int ok = 0;
        int failed = 0;
        int skipped = 0;
        for (int i = 4; i < args.length; i++) {
            final List<Path> files;
            try (Stream<Path> s = Files.list(Path.of(args[i]))) {
                files = s.filter(p -> p.toString().endsWith(".json")).sorted().toList();
            }
            for (final Path file : files) {
                final String name = file.getFileName().toString().replaceAll("\\.json$", "");
                final String className = index.get(name);
                if (className == null) {
                    skipped++;
                    continue;
                }
                try {
                    final JsonNode tree = mapper.readTree(Files.readString(file));
                    if (tree instanceof ObjectNode objectNode) {
                        objectNode.remove("_metadata");
                    }
                    final Object event = mapper.readValue(mapper.writeValueAsString(tree), Class.forName(className));
                    final String direct = mapper.writeValueAsString(event);
                    final String viaJsonObject = mapper.readValue(direct, jsonObjectClass).toString();
                    Files.writeString(out.resolve(name + ".direct.json"), direct, StandardCharsets.UTF_8);
                    Files.writeString(out.resolve(name + ".jsonobject.json"), viaJsonObject, StandardCharsets.UTF_8);
                    ok++;
                } catch (final Exception e) {
                    Files.writeString(out.resolve(name + ".error.txt"),
                            e.getClass().getName() + ": " + String.valueOf(e.getMessage()).lines().findFirst().orElse(""),
                            StandardCharsets.UTF_8);
                    failed++;
                }
            }
        }
        System.out.printf("%s: converted=%d failed=%d skipped(no event class)=%d%n", args[0], ok, failed, skipped);
    }
}
