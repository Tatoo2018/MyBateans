package com.jhappy.mybateans.indexing;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class MapperIndexData implements Serializable {

    private static final long serialVersionUID = 1L;

    private String namespace;
    private int namespaceOffset = -1;
    private List<StatementEntry> statements = new ArrayList<>();

    public MapperIndexData() {
    }

    public String getNamespace() {
        return namespace;
    }

    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }

    public int getNamespaceOffset() {
        return namespaceOffset;
    }

    public void setNamespaceOffset(int namespaceOffset) {
        this.namespaceOffset = namespaceOffset;
    }

    public List<StatementEntry> getStatements() {
        return statements;
    }

    public void setStatements(List<StatementEntry> statements) {
        this.statements = (statements != null) ? new ArrayList<>(statements) : new ArrayList<>();
    }

    public void addStatement(StatementEntry entry) {
        if (entry != null) {
            this.statements.add(entry);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MapperIndexData that)) {
            return false;
        }
        return namespaceOffset == that.namespaceOffset
                && Objects.equals(namespace, that.namespace)
                && Objects.equals(statements, that.statements);
    }

    @Override
    public int hashCode() {
        return Objects.hash(namespace, namespaceOffset, statements);
    }

    public static class StatementEntry implements Serializable {

        private static final long serialVersionUID = 1L;

        private String tagName;
        private String id;
        private int idOffset = -1;

        public StatementEntry() {
        }

        public StatementEntry(String tagName, String id, int idOffset) {
            this.tagName = tagName;
            this.id = id;
            this.idOffset = idOffset;
        }

        public String getTagName() {
            return tagName;
        }

        public void setTagName(String tagName) {
            this.tagName = tagName;
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public int getIdOffset() {
            return idOffset;
        }

        public void setIdOffset(int idOffset) {
            this.idOffset = idOffset;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof StatementEntry that)) {
                return false;
            }
            return idOffset == that.idOffset
                    && Objects.equals(tagName, that.tagName)
                    && Objects.equals(id, that.id);
        }

        @Override
        public int hashCode() {
            return Objects.hash(tagName, id, idOffset);
        }
    }
}