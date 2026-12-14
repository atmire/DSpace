/**
 * The contents of this file are subject to the license and copyright
 * detailed in the LICENSE and NOTICE files at the root of the source
 * tree and available online at
 *
 * http://www.dspace.org/license/
 */
package org.dspace.content;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.dspace.content.enhancer.generator.RelationshipMetadataGenerator;

/**
 * Spring-configurable definition of a relationship between two Item entity types.
 *
 * Defines the primary metadata field on each endpoint and the generators
 * responsible for additional metadata associated with the relationship.
 * The configuration is identified by a stable key persisted on the Relationship.
 *
 * @author Ben Bosman (ben . bosman at atmire.com)
 */
public class RelationshipTypeConfiguration {
    private final String id;

    private final String leftPrimaryMetadataField;
    private final String rightPrimaryMetadataField;

    private final Set<String> leftEntityTypes;
    private final Set<String> rightEntityTypes;

    private final Map<String, RelationshipMetadataGenerator> leftMetadataGenerators;
    private final Map<String, RelationshipMetadataGenerator> rightMetadataGenerators;

    /**
     * Creates a relationship configuration with the specified endpoint entity types,
     * primary metadata fields and additional metadata generators.
     *
     * Primary metadata fields may be null when not configured.
     * Empty entity-type sets represent unrestricted endpoints for authority-derived
     * configurations.
     */
    public RelationshipTypeConfiguration(
        String id,
        Set<String> leftEntityTypes,
        Set<String> rightEntityTypes,
        String leftPrimaryMetadataField,
        String rightPrimaryMetadataField,
        Map<String, RelationshipMetadataGenerator> leftMetadataGenerators,
        Map<String, RelationshipMetadataGenerator> rightMetadataGenerators) {

        if (id == null || id.isBlank() || id.length() > 255) {
            throw new IllegalArgumentException(
                "A non-empty relationship config key of at most 255 characters is required");
        }

        this.id = id;
        this.leftEntityTypes = Set.copyOf(leftEntityTypes);
        this.rightEntityTypes = Set.copyOf(rightEntityTypes);
        this.leftPrimaryMetadataField = leftPrimaryMetadataField;
        this.rightPrimaryMetadataField = rightPrimaryMetadataField;
        this.leftMetadataGenerators = copyMetadataGenerators(leftMetadataGenerators, "left");
        this.rightMetadataGenerators = copyMetadataGenerators(rightMetadataGenerators, "right");
    }

    public String getId() {
        return id;
    }

    public Optional<String> getLeftPrimaryMetadataField() {
        return Optional.ofNullable(leftPrimaryMetadataField);
    }

    public Optional<String> getRightPrimaryMetadataField() {
        return Optional.ofNullable(rightPrimaryMetadataField);
    }

    public Set<String> getLeftEntityTypes() {
        return leftEntityTypes;
    }

    public Set<String> getRightEntityTypes() {
        return rightEntityTypes;
    }

    public Map<String, RelationshipMetadataGenerator> getLeftMetadataGenerators() {
        return leftMetadataGenerators;
    }

    public Map<String, RelationshipMetadataGenerator> getRightMetadataGenerators() {
        return rightMetadataGenerators;
    }

    public Set<String> getLeftAdditionalMetadataFields() {
        return leftMetadataGenerators.keySet();
    }

    public Set<String> getRightAdditionalMetadataFields() {
        return rightMetadataGenerators.keySet();
    }

    /**
     * Creates an immutable copy of the generator mappings while retaining
     * the original generator instances.
     */
    private static Map<String, RelationshipMetadataGenerator> copyMetadataGenerators(
        Map<String, RelationshipMetadataGenerator> generators, String side) {

        if (generators.values().stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                "Metadata generators cannot be null on the " + side + " endpoint");
        }

        return Map.copyOf(generators);
    }

    /**
     * Creates a configuration with the supplied metadata generator mappings,
     * preserving all other configuration properties.
     *
     * The original configuration remains unchanged.
     *
     * @param leftGenerators  metadata generators for the left endpoint
     * @param rightGenerators metadata generators for the right endpoint
     * @return a configuration with the supplied generator mappings
     */
    public RelationshipTypeConfiguration withMetadataGenerators(
        Map<String, RelationshipMetadataGenerator> leftGenerators,
        Map<String, RelationshipMetadataGenerator> rightGenerators) {

        return new RelationshipTypeConfiguration(
            id,
            leftEntityTypes,
            rightEntityTypes,
            leftPrimaryMetadataField,
            rightPrimaryMetadataField,
            leftGenerators,
            rightGenerators);
    }

    /**
     * Checks whether the owner entity type is supported by the endpoint.
     * An empty set allows any entity type, including untyped items.
     */
    private boolean matchesOwnerType(Set<String> entityTypes, String ownerEntityType) {
        return entityTypes.isEmpty()
            || (ownerEntityType != null && entityTypes.contains(ownerEntityType));
    }

    /**
     * Resolves the owning endpoint using the primary metadata field and the owner's entity type.
     * Empty entity-type sets are treated as unrestricted for authority-derived configurations.
     *
     * @throws IllegalArgumentException if neither endpoint or both endpoints match
     */
    public boolean isOwnerOnLeft(String field, String ownerEntityType) {
        boolean left = field.equals(leftPrimaryMetadataField) && matchesOwnerType(leftEntityTypes, ownerEntityType);
        boolean right = field.equals(rightPrimaryMetadataField) && matchesOwnerType(rightEntityTypes, ownerEntityType);

        if (left == right) {
            throw new IllegalArgumentException(
                "Field " + field + " and entity type " + ownerEntityType
                    + " must match exactly one side of relationship configuration " + id);
        }

        return left;
    }

    /**
     * Checks whether the field is configured as primary metadata for the given owner entity type.
     */
    public boolean mapsField(String field, String ownerEntityType) {
        return (field.equals(leftPrimaryMetadataField) && matchesOwnerType(leftEntityTypes, ownerEntityType))
            || (field.equals(rightPrimaryMetadataField) && matchesOwnerType(rightEntityTypes, ownerEntityType));
    }
}
