package com.jhappy.mybateans.indexing;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * dx
 * @author th
 */
public class TypeAliasesConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<AliasEntry> aliases = new ArrayList<>();
    private List<PackageEntry> packages = new ArrayList<>();

    public TypeAliasesConfig() {
    }

    public TypeAliasesConfig(List<AliasEntry> aliases, List<PackageEntry> packages) {
        if (aliases != null) {
            this.aliases = new ArrayList<>(aliases);
        }
        if (packages != null) {
            this.packages = new ArrayList<>(packages);
        }
    }

    public List<AliasEntry> getAliases() {
        return aliases;
    }

    public void setAliases(List<AliasEntry> aliases) {
        this.aliases = (aliases != null) ? new ArrayList<>(aliases) : new ArrayList<>();
    }

    public List<PackageEntry> getPackages() {
        return packages;
    }

    public void setPackages(List<PackageEntry> packages) {
        this.packages = (packages != null) ? new ArrayList<>(packages) : new ArrayList<>();
    }

    public void addAlias(AliasEntry entry) {
        if (entry != null) {
            this.aliases.add(entry);
        }
    }

    public void addPackage(PackageEntry entry) {
        if (entry != null) {
            this.packages.add(entry);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TypeAliasesConfig that)) {
            return false;
        }
        return Objects.equals(aliases, that.aliases)
                && Objects.equals(packages, that.packages);
    }

    @Override
    public int hashCode() {
        return Objects.hash(aliases, packages);
    }

    public static class AliasEntry implements Serializable {

        private static final long serialVersionUID = 1L;

        private String alias;
        private int aliasOffset = -1;
        private String type;
        private int typeOffset = -1;

        public AliasEntry() {
        }

        public AliasEntry(String alias, int aliasOffset, String type, int typeOffset) {
            this.alias = alias;
            this.aliasOffset = aliasOffset;
            this.type = type;
            this.typeOffset = typeOffset;
        }

        public String getAlias() {
            return alias;
        }

        public void setAlias(String alias) {
            this.alias = alias;
        }

        public int getAliasOffset() {
            return aliasOffset;
        }

        public void setAliasOffset(int aliasOffset) {
            this.aliasOffset = aliasOffset;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public int getTypeOffset() {
            return typeOffset;
        }

        public void setTypeOffset(int typeOffset) {
            this.typeOffset = typeOffset;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof AliasEntry that)) {
                return false;
            }
            return aliasOffset == that.aliasOffset
                    && typeOffset == that.typeOffset
                    && Objects.equals(alias, that.alias)
                    && Objects.equals(type, that.type);
        }

        @Override
        public int hashCode() {
            return Objects.hash(alias, aliasOffset, type, typeOffset);
        }
    }

    public static class PackageEntry implements Serializable {

        private static final long serialVersionUID = 1L;

        private String name;
        private int nameOffset = -1;

        public PackageEntry() {
        }

        public PackageEntry(String name, int nameOffset) {
            this.name = name;
            this.nameOffset = nameOffset;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getNameOffset() {
            return nameOffset;
        }

        public void setNameOffset(int nameOffset) {
            this.nameOffset = nameOffset;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof PackageEntry that)) {
                return false;
            }
            return nameOffset == that.nameOffset
                    && Objects.equals(name, that.name);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, nameOffset);
        }
    }
}