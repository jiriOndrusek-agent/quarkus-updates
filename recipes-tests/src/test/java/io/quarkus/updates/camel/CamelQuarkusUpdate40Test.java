package io.quarkus.updates.camel;

import org.junit.jupiter.api.Test;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.maven.Assertions.pomXml;
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

/**
 * Camel Quarkus specific rules of the 3.40 -> 4.0 update (4.0.yaml), from the
 * <a href="https://github.com/apache/camel-quarkus/blob/main/docs/modules/ROOT/pages/migration-guide/4.0.0.adoc">Camel Quarkus 4.0.0 migration guide</a>.
 * Java sources are parsed against the Camel Quarkus 3.40 jars that still contain the moved types.
 */
public class CamelQuarkusUpdate40Test implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        CamelQuarkusTestUtil.recipe4_0(spec)
                .parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(),
                                "camel-quarkus-core-deployment-3.40.1", "camel-quarkus-langchain4j-ingest-3.40.1"))
                .typeValidationOptions(TypeValidation.none());
    }

    @Test
    void removedQuarkusCamelPropertiesAreRenamedInProperties() {
        rewriteRun(properties(
                """
                        quarkus.camel.trace.enabled=true
                        quarkus.camel.trace.backlog-size=200
                        quarkus.camel.type-converter.statistics-enabled=true
                        quarkus.camel.source-location-enabled=true
                        %dev.quarkus.camel.trace.standby=true
                        """,
                """
                        camel.trace.enabled=true
                        camel.trace.backlog-size=200
                        camel.main.typeConverterStatisticsEnabled=true
                        camel.main.sourceLocationEnabled=true
                        %dev.camel.trace.standby=true
                        """,
                spec -> spec.path("src/main/resources/application.properties")));
    }

    @Test
    void removedQuarkusCamelPropertiesAreRenamedInYaml() {
        rewriteRun(yaml(
                """
                        quarkus:
                          camel:
                            trace:
                              enabled: true
                            type-converter:
                              statistics-enabled: true
                            source-location-enabled: true
                        """,
                """
                        camel:
                          trace:
                            enabled: true
                          main:
                            typeConverterStatisticsEnabled: true
                            sourceLocationEnabled: true
                        """,
                spec -> spec.path("src/main/resources/application.yaml")));
    }

    /** csimple and splunk name a single replacement extension in the guide. */
    @Test
    void removedExtensionsWithOneReplacementAreChanged() {
        rewriteRun(pomXml(
                pom("""
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-csimple</artifactId>
                                </dependency>
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-splunk</artifactId>
                                </dependency>
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-junit5</artifactId>
                                    <scope>test</scope>
                                </dependency>
                        """),
                pom("""
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-core</artifactId>
                                </dependency>
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-splunk-hec</artifactId>
                                </dependency>
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-junit</artifactId>
                                    <scope>test</scope>
                                </dependency>
                        """)));
    }

    /**
     * headersmap, reactive-executor and threadpoolfactory-vertx need no replacement and are removed.
     * ognl and langchain4j-tools have several alternatives, so they are left for a manual change.
     */
    @Test
    void removedExtensionsWithoutReplacementAreRemoved() {
        rewriteRun(pomXml(
                pom("""
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-headersmap</artifactId>
                                </dependency>
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-reactive-executor</artifactId>
                                </dependency>
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-threadpoolfactory-vertx</artifactId>
                                </dependency>
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-ognl</artifactId>
                                </dependency>
                        """),
                pom("""
                                <dependency>
                                    <groupId>org.apache.camel.quarkus</groupId>
                                    <artifactId>camel-quarkus-ognl</artifactId>
                                </dependency>
                        """)));
    }

    @Test
    void junit5PackageIsRenamedToJunit6() {
        rewriteRun(java(
                """
                        import org.apache.camel.test.junit5.CamelTestSupport;

                        public abstract class JunitTest extends CamelTestSupport {
                        }
                        """,
                """
                        import org.apache.camel.test.junit6.CamelTestSupport;

                        public abstract class JunitTest extends CamelTestSupport {
                        }
                        """));
    }

    @Test
    void ingestResultAndMetadataKeysMoveToTheCamelComponent() {
        rewriteRun(java(
                """
                        import org.apache.camel.quarkus.component.langchain4j.ingest.core.IngestResult;
                        import org.apache.camel.quarkus.component.langchain4j.ingest.core.IngestService;

                        public class IngestReader {
                            String read(IngestResult result) {
                                return IngestService.METADATA_DOCUMENT_ID + IngestService.METADATA_PIPELINE + result;
                            }
                        }
                        """,
                """
                        import org.apache.camel.component.langchain4j.ingest.IngestResult;
                        import org.apache.camel.component.langchain4j.ingest.LangChain4jIngest;

                        public class IngestReader {
                            String read(IngestResult result) {
                                return LangChain4jIngest.METADATA_DOCUMENT_ID + LangChain4jIngest.METADATA_PIPELINE + result;
                            }
                        }
                        """));
    }

    @Test
    void relocatedCoreBuildItemsAreImportedFromTheirNewPackages() {
        rewriteRun(java(
                """
                        import org.apache.camel.quarkus.core.deployment.main.CamelMainHelper;
                        import org.apache.camel.quarkus.core.deployment.main.spi.CamelMainBuildItem;
                        import org.apache.camel.quarkus.core.deployment.main.spi.CamelMainListenerBuildItem;

                        public class MyExtensionProcessor {
                            CamelMainBuildItem main;
                            CamelMainListenerBuildItem listener;
                            CamelMainHelper helper;
                        }
                        """,
                """
                        import org.apache.camel.quarkus.core.deployment.spi.CamelMainBuildItem;
                        import org.apache.camel.quarkus.core.deployment.spi.CamelMainListenerBuildItem;
                        import org.apache.camel.quarkus.core.deployment.util.CamelMainHelper;

                        public class MyExtensionProcessor {
                            CamelMainBuildItem main;
                            CamelMainListenerBuildItem listener;
                            CamelMainHelper helper;
                        }
                        """));
    }

    /** A pom importing the Camel Quarkus 3.40 BOM with the given dependencies. */
    private static String pom(String dependencies) {
        return """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <groupId>org.acme</groupId>
                    <artifactId>test</artifactId>
                    <version>1.0.0</version>
                    <dependencyManagement>
                        <dependencies>
                            <dependency>
                                <groupId>org.apache.camel.quarkus</groupId>
                                <artifactId>camel-quarkus-bom</artifactId>
                                <version>3.40.1</version>
                                <type>pom</type>
                                <scope>import</scope>
                            </dependency>
                        </dependencies>
                    </dependencyManagement>
                    <dependencies>
                %s    </dependencies>
                </project>
                """.formatted(dependencies);
    }
}
