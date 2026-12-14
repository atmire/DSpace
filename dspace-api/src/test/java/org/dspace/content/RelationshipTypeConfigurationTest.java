/**
 * The contents of this file are subject to the license and copyright
 * detailed in the LICENSE and NOTICE files at the root of the source
 * tree and available online at
 *
 * http://www.dspace.org/license/
 */
package org.dspace.content;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.dspace.content.enhancer.generator.RelationshipMetadataGenerator;
import org.dspace.content.enhancer.generator.impl.SourceFieldMetadataGenerator;
import org.junit.Before;
import org.junit.Test;
import org.springframework.context.support.ClassPathXmlApplicationContext;

/**
 * Unit tests for {@link RelationshipTypeConfiguration}.
 */
public class RelationshipTypeConfigurationTest {

    private RelationshipTypeConfiguration configuration;

    @Before
    public void setUp() {
        configuration = configurationWithId("authority:dc.contributor.author");
    }

    private RelationshipTypeConfiguration configurationWithId(String id) {
        return new RelationshipTypeConfiguration(
            id, Set.of(), Set.of(), null, null, Map.of(), Map.of());
    }

    private RelationshipTypeConfiguration configuration(
        Set<String> leftTypes, Set<String> rightTypes,
        String leftField, String rightField,
        Map<String, RelationshipMetadataGenerator> leftGenerators,
        Map<String, RelationshipMetadataGenerator> rightGenerators) {
        return new RelationshipTypeConfiguration(
            "authority:dc.contributor.author", leftTypes, rightTypes,
            leftField, rightField, leftGenerators, rightGenerators);
    }

    @Test
    public void testConstructorId() {
        assertEquals("authority:dc.contributor.author", configuration.getId());
    }

    @Test
    public void testConstructorIdRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> configurationWithId(null));
    }

    @Test
    public void testConstructorIdRejectsBlank() {
        assertThrows(IllegalArgumentException.class, () -> configurationWithId("   "));
    }

    @Test
    public void testConstructorIdRejectsTooLong() {
        assertThrows(IllegalArgumentException.class, () -> configurationWithId("a".repeat(256)));
    }

    @Test
    public void testConstructorIdAcceptsMaximumLength() {
        String id = "a".repeat(255);

        configuration = configurationWithId(id);

        assertEquals(id, configuration.getId());
    }

    @Test
    public void testPrimaryMetadataFields() {
        configuration = configuration(
            Set.of(), Set.of(),
            "dc.contributor.author", "person.identifier.orcid",
            Map.of(), Map.of());

        assertEquals("dc.contributor.author",
                     configuration.getLeftPrimaryMetadataField().orElse(null));
        assertEquals("person.identifier.orcid",
                     configuration.getRightPrimaryMetadataField().orElse(null));
    }

    @Test
    public void testPrimaryMetadataFieldsAreOptional() {
        assertTrue(configuration.getLeftPrimaryMetadataField().isEmpty());
        assertTrue(configuration.getRightPrimaryMetadataField().isEmpty());

        configuration = configuration(
            Set.of(), Set.of(), null, "person.identifier.orcid", Map.of(), Map.of());

        assertTrue(configuration.getLeftPrimaryMetadataField().isEmpty());
        assertEquals("person.identifier.orcid", configuration.getRightPrimaryMetadataField().orElse(null));
    }

    @Test
    public void testEntityTypes() {
        configuration = configuration(
            Set.of("Publication", "Book"), Set.of("Person"),
            null, null,
            Map.of(), Map.of());

        assertEquals(Set.of("Publication", "Book"), configuration.getLeftEntityTypes());
        assertEquals(Set.of("Person"), configuration.getRightEntityTypes());
    }

    @Test
    public void testEntityTypesAreDefensivelyCopied() {
        Set<String> types = new HashSet<>(Set.of("Publication"));
        configuration = configuration(
            types, Set.of(),
            null, null,
            Map.of(), Map.of());

        // Changing the original set must not affect the configuration.
        types.add("Book");

        assertEquals(Set.of("Publication"), configuration.getLeftEntityTypes());

        // The returned set must not be modifiable.
        assertThrows(UnsupportedOperationException.class,
                     () -> configuration.getLeftEntityTypes().add("Book"));
    }

    @Test
    public void testMetadataGenerators() {
        RelationshipMetadataGenerator leftGenerator =
            mock(RelationshipMetadataGenerator.class);
        RelationshipMetadataGenerator rightGenerator =
            mock(RelationshipMetadataGenerator.class);

        configuration = configuration(
            Set.of(), Set.of(),
            null, null,
            Map.of("person.identifier.orcid", leftGenerator), Map.of("dc.description", rightGenerator));

        assertSame(leftGenerator,
                   configuration.getLeftMetadataGenerators().get("person.identifier.orcid"));
        assertSame(rightGenerator,
                   configuration.getRightMetadataGenerators().get("dc.description"));
    }

    @Test
    public void testAdditionalMetadataFieldsAreDerivedFromGenerators() {
        RelationshipMetadataGenerator generator =
            mock(RelationshipMetadataGenerator.class);

        configuration = configuration(
            Set.of(), Set.of(),
            null, null,
            Map.of(
                "person.identifier.orcid", generator,
                "dc.description", generator
            ), Map.of());

        assertEquals(Set.of("person.identifier.orcid", "dc.description"),
                     configuration.getLeftAdditionalMetadataFields());
        assertTrue(configuration.getRightAdditionalMetadataFields().isEmpty());
    }

    @Test
    public void testMetadataGeneratorsAreDefensivelyCopied() {
        RelationshipMetadataGenerator generator =
            mock(RelationshipMetadataGenerator.class);

        Map<String, RelationshipMetadataGenerator> generators = new HashMap<>();
        generators.put("person.identifier.orcid", generator);

        configuration = configuration(
            Set.of(), Set.of(),
            null, null,
            generators, Map.of());

        // Changing the original map must not affect the configuration.
        generators.clear();

        assertEquals(Set.of("person.identifier.orcid"),
                     configuration.getLeftAdditionalMetadataFields());

        // The returned map must not be modifiable.
        assertThrows(UnsupportedOperationException.class,
                     () -> configuration.getLeftMetadataGenerators().clear());
    }

    @Test
    public void testNullMetadataGeneratorsAreRejected() {
        Map<String, RelationshipMetadataGenerator> generators = new HashMap<>();
        generators.put("person.identifier.orcid", null);

        assertThrows(IllegalArgumentException.class,
                     () -> configuration(
                         Set.of(), Set.of(), null, null, generators, Map.of()));
        assertThrows(IllegalArgumentException.class,
                     () -> configuration(
                         Set.of(), Set.of(), null, null, Map.of(), generators));
    }

    @Test
    public void testNullMetadataGeneratorMessagesIdentifyEndpoint() {
        Map<String, RelationshipMetadataGenerator> generators = new HashMap<>();
        generators.put("person.identifier.orcid", null);

        IllegalArgumentException left = assertThrows(IllegalArgumentException.class,
                                                     () -> configuration(
                                                         Set.of(), Set.of(), null, null, generators, Map.of()));
        IllegalArgumentException right = assertThrows(IllegalArgumentException.class,
                                                      () -> configuration(
                                                          Set.of(), Set.of(), null, null, Map.of(), generators));

        assertEquals("Metadata generators cannot be null on the left endpoint", left.getMessage());
        assertEquals("Metadata generators cannot be null on the right endpoint", right.getMessage());
    }

    @Test
    public void testMetadataGeneratorSourceFieldIsAvailableThroughConfiguration() {
        RelationshipMetadataGenerator generator = mock(RelationshipMetadataGenerator.class);
        when(generator.getSourceField()).thenReturn("person.identifier.orcid");

        configuration = configuration(
            Set.of(), Set.of(),
            null, null,
            Map.of("additional.identifier.orcid", generator), Map.of());

        RelationshipMetadataGenerator configured =
            configuration.getLeftMetadataGenerators().get("additional.identifier.orcid");

        assertSame(generator, configured);
        assertEquals("person.identifier.orcid", configured.getSourceField());
        assertEquals(Set.of("additional.identifier.orcid"), configuration.getLeftAdditionalMetadataFields());
    }

    @Test
    public void testIsOwnerOnLeft() {
        configuration = configuration(
            Set.of(), Set.of(),
            "dc.contributor.author", "person.identifier.orcid",
            Map.of(), Map.of());

        assertTrue(configuration.isOwnerOnLeft("dc.contributor.author", "Publication"));
        assertFalse(configuration.isOwnerOnLeft("person.identifier.orcid", "Person"));
    }

    @Test
    public void testIsOwnerOnLeftRejectsUnknownField() {
        configuration = configuration(
            Set.of(), Set.of(),
            "dc.contributor.author", null,
            Map.of(), Map.of());

        assertThrows(IllegalArgumentException.class,
                     () -> configuration.isOwnerOnLeft("dc.title", "Publication"));
    }

    @Test
    public void testIsOwnerOnLeftRejectsAmbiguousField() {
        configuration = configuration(
            Set.of(), Set.of(),
            "dc.contributor.author", "dc.contributor.author",
            Map.of(), Map.of());

        assertThrows(IllegalArgumentException.class,
                     () -> configuration.isOwnerOnLeft("dc.contributor.author", "Publication"));
    }

    @Test
    public void testMapsFieldMatchesPrimaryMetadataOnly() {
        RelationshipMetadataGenerator generator =
            mock(RelationshipMetadataGenerator.class);

        configuration = configuration(
            Set.of(), Set.of(),
            "dc.contributor.author", "dc.relation.isAuthorOfPublication",
            Map.of("person.identifier.orcid", generator), Map.of());

        assertTrue(configuration.mapsField("dc.contributor.author", "Publication"));
        assertTrue(configuration.mapsField("dc.relation.isAuthorOfPublication", "Person"));

        // Additional metadata must not be treated as a primary relationship field.
        assertFalse(configuration.mapsField("person.identifier.orcid", "Person"));
        assertFalse(configuration.mapsField("dc.title", "Publication"));
    }

    @Test
    public void testMapsFieldWithNoPrimaryMetadata() {
        assertFalse(configuration.mapsField("dc.contributor.author", "Publication"));
    }

    @Test
    public void testInlineMetadataGeneratorLoadedFromSpringXml() {
        try (ClassPathXmlApplicationContext context = new ClassPathXmlApplicationContext(
            "org/dspace/content/relationship-configuration-test.xml")) {

            RelationshipTypeConfiguration configuration =
                context.getBean("testPublicationAuthorRelationship", RelationshipTypeConfiguration.class);

            assertEquals("authority:ds-rel-test.contributor.author", configuration.getId());

            assertEquals(Set.of("Publication"), configuration.getLeftEntityTypes());
            assertEquals(Set.of("Person"), configuration.getRightEntityTypes());
            assertEquals("ds-rel-test.contributor.author", configuration.getLeftPrimaryMetadataField().orElse(null));
            assertTrue(configuration.getRightPrimaryMetadataField().isEmpty());

            RelationshipMetadataGenerator generator =
                configuration.getLeftMetadataGenerators().get("additional.test.orcid");

            assertTrue(generator instanceof SourceFieldMetadataGenerator);
            assertEquals("person.identifier.orcid", generator.getSourceField());
            assertTrue(configuration.getRightMetadataGenerators().isEmpty());
        }
    }

    @Test
    public void testIsOwnerOnLeftWithSameFieldAndDifferentEntityTypes() {
        configuration = configuration(
            Set.of("Publication"), Set.of("DataSet"),
            "dc.title", "dc.title",
            Map.of(), Map.of());

        assertTrue(configuration.isOwnerOnLeft("dc.title", "Publication"));
        assertFalse(configuration.isOwnerOnLeft("dc.title", "DataSet"));

        assertTrue(configuration.mapsField("dc.title", "Publication"));
        assertTrue(configuration.mapsField("dc.title", "DataSet"));
        assertFalse(configuration.mapsField("dc.title", "Person"));
    }

    @Test
    public void testIsOwnerOnLeftRejectsUnsupportedEntityType() {
        configuration = configuration(
            Set.of("Publication"), Set.of("Person"),
            "dc.title", null,
            Map.of(), Map.of());

        assertThrows(IllegalArgumentException.class,
                     () -> configuration.isOwnerOnLeft("dc.title", "DataSet"));
    }

    @Test
    public void testWithMetadataGeneratorsPreservesConfigurationProperties() {
        RelationshipMetadataGenerator retainedGenerator = mock(RelationshipMetadataGenerator.class);
        RelationshipMetadataGenerator removedGenerator = mock(RelationshipMetadataGenerator.class);
        RelationshipMetadataGenerator rightGenerator = mock(RelationshipMetadataGenerator.class);

        configuration = configuration(
            Set.of("Publication"), Set.of("Person"),
            "dc.contributor.author", "dc.relation.isAuthorOfPublication",
            Map.of("dc.description", retainedGenerator, "additional.identifier.orcid", removedGenerator),
            Map.of("dc.title", rightGenerator));

        Map<String, RelationshipMetadataGenerator> filteredGenerators = new HashMap<>();
        filteredGenerators.put("dc.description", retainedGenerator);
        RelationshipTypeConfiguration filtered = configuration.withMetadataGenerators(
            filteredGenerators, configuration.getRightMetadataGenerators());
        filteredGenerators.clear();

        assertEquals(configuration.getId(), filtered.getId());
        assertEquals(configuration.getLeftEntityTypes(), filtered.getLeftEntityTypes());
        assertEquals(configuration.getRightEntityTypes(), filtered.getRightEntityTypes());
        assertEquals(configuration.getLeftPrimaryMetadataField(), filtered.getLeftPrimaryMetadataField());
        assertEquals(configuration.getRightPrimaryMetadataField(), filtered.getRightPrimaryMetadataField());

        assertEquals(Set.of("dc.description"), filtered.getLeftAdditionalMetadataFields());
        assertEquals(Set.of("dc.title"), filtered.getRightAdditionalMetadataFields());
        assertSame(retainedGenerator, filtered.getLeftMetadataGenerators().get("dc.description"));
        assertSame(rightGenerator, filtered.getRightMetadataGenerators().get("dc.title"));
        assertThrows(UnsupportedOperationException.class, () -> filtered.getLeftMetadataGenerators().clear());

        // The original configuration and generator mappings remain unchanged.
        assertEquals(Set.of("dc.description", "additional.identifier.orcid"),
                     configuration.getLeftAdditionalMetadataFields());
        assertSame(retainedGenerator, configuration.getLeftMetadataGenerators().get("dc.description"));
        assertSame(removedGenerator, configuration.getLeftMetadataGenerators().get("additional.identifier.orcid"));
        assertSame(rightGenerator, configuration.getRightMetadataGenerators().get("dc.title"));
    }

    @Test
    public void testNullOwnerEntityTypeWithRestrictedEntityTypes() {
        configuration = new RelationshipTypeConfiguration(
            "authority:dc.contributor.author",
            Set.of("Publication"),
            Set.of("Person"),
            "dc.contributor.author",
            "dc.title",
            Map.of(),
            Map.of());

        assertFalse(configuration.mapsField("dc.contributor.author", null));
        assertFalse(configuration.mapsField("dc.title", null));

        assertThrows(IllegalArgumentException.class,
                     () -> configuration.isOwnerOnLeft("dc.contributor.author", null));
        assertThrows(IllegalArgumentException.class,
                     () -> configuration.isOwnerOnLeft("dc.title", null));
    }

    @Test
    public void testNullOwnerEntityTypeWithUnrestrictedEntityTypes() {
        configuration = new RelationshipTypeConfiguration(
            "authority:dc.contributor.author",
            Set.of(),
            Set.of(),
            "dc.contributor.author",
            "dc.title",
            Map.of(),
            Map.of());

        assertTrue(configuration.mapsField("dc.contributor.author", null));
        assertTrue(configuration.mapsField("dc.title", null));

        assertTrue(configuration.isOwnerOnLeft("dc.contributor.author", null));
        assertFalse(configuration.isOwnerOnLeft("dc.title", null));
    }
}
