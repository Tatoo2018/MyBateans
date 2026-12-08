/*
 * The MIT License
 *
 * Copyright 2026 th.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package com.jhappy.mybateans.indexing;


import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class MappersConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum EntryKind {
        RESOURCE("resource"),
        URL("url"),
        CLASS("class"),
        PACKAGE("package");

        private final String attrName;

        EntryKind(String attrName) {
            this.attrName = attrName;
        }

        public String getAttrName() {
            return attrName;
        }
    }

    public static class MapperEntry implements Serializable {

        private static final long serialVersionUID = 1L;

        private EntryKind kind;
        private String value;
        private int offset = -1;

        public MapperEntry() {
        }

        public MapperEntry(EntryKind kind, String value) {
            this(kind, value, -1);
        }

        public MapperEntry(EntryKind kind, String value, int offset) {
            this.kind = kind;
            this.value = value;
            this.offset = offset;
        }

        public EntryKind getKind() {
            return kind;
        }

        public void setKind(EntryKind kind) {
            this.kind = kind;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }

        public int getOffset() {
            return offset;
        }

        public void setOffset(int offset) {
            this.offset = offset;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof MapperEntry that)) {
                return false;
            }
            return offset == that.offset
                    && kind == that.kind
                    && Objects.equals(value, that.value);
        }

        @Override
        public int hashCode() {
            return Objects.hash(kind, value, offset);
        }

        @Override
        public String toString() {
            return "MapperEntry{"
                    + "kind=" + kind
                    + ", value='" + value + '\''
                    + ", offset=" + offset
                    + '}';
        }
    }

    private List<MapperEntry> entries = new ArrayList<>();

    public MappersConfig() {
    }

    public MappersConfig(List<MapperEntry> entries) {
        setEntries(entries);
    }

    public List<MapperEntry> getEntries() {
        return entries;
    }

    public void setEntries(List<MapperEntry> entries) {
        this.entries = (entries == null) ? new ArrayList<>() : new ArrayList<>(entries);
    }

    public void addEntry(MapperEntry entry) {
        if (entry != null) {
            this.entries.add(entry);
        }
    }

    public void addResource(String resource, int offset) {
        addEntry(new MapperEntry(EntryKind.RESOURCE, resource, offset));
    }

    public void addUrl(String url, int offset) {
        addEntry(new MapperEntry(EntryKind.URL, url, offset));
    }

    public void addClass(String className, int offset) {
        addEntry(new MapperEntry(EntryKind.CLASS, className, offset));
    }

    public void addPackage(String packageName, int offset) {
        addEntry(new MapperEntry(EntryKind.PACKAGE, packageName, offset));
    }

    public List<MapperEntry> getByKind(EntryKind kind) {
        if (kind == null || entries.isEmpty()) {
            return Collections.emptyList();
        }
        List<MapperEntry> matched = new ArrayList<>();
        for (MapperEntry entry : entries) {
            if (entry != null && entry.getKind() == kind) {
                matched.add(entry);
            }
        }
        return matched;
    }

    public List<String> getValuesByKind(EntryKind kind) {
        List<MapperEntry> matched = getByKind(kind);
        if (matched.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> values = new ArrayList<>(matched.size());
        for (MapperEntry entry : matched) {
            if (entry.getValue() != null) {
                values.add(entry.getValue());
            }
        }
        return values;
    }

    public void clear() {
        entries.clear();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MappersConfig that)) {
            return false;
        }
        return Objects.equals(entries, that.entries);
    }

    @Override
    public int hashCode() {
        return Objects.hash(entries);
    }

    @Override
    public String toString() {
        return "MappersConfig{entries=" + entries + '}';
    }
}