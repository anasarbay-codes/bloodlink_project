package com.blood.bloodlink.config;

import java.util.Set;
import org.hibernate.boot.model.relational.Namespace;
import org.hibernate.boot.model.relational.Sequence;
import org.hibernate.mapping.Table;
import org.hibernate.tool.schema.internal.DefaultSchemaFilterProvider;
import org.hibernate.tool.schema.spi.SchemaFilter;

/** Keeps validation enabled for the V1–V2 development schema. */
public class DonorOnlySchemaFilterProvider extends DefaultSchemaFilterProvider {
    private static final Set<String> FULL_PROFILE_TABLES =
            Set.of("blood_requests", "interactions", "interaction_contact_shares");
    private static final SchemaFilter VALIDATE = new SchemaFilter() {
        @Override
        public boolean includeNamespace(Namespace namespace) {
            return true;
        }

        @Override
        public boolean includeTable(Table table) {
            return !FULL_PROFILE_TABLES.contains(table.getName());
        }

        @Override
        public boolean includeSequence(Sequence sequence) {
            return true;
        }
    };

    @Override
    public SchemaFilter getValidateFilter() {
        return VALIDATE;
    }
}
