package com.jhappy.mybateans.indexing;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.netbeans.modules.parsing.spi.indexing.CustomIndexer;
import org.netbeans.modules.parsing.spi.indexing.CustomIndexerFactory;
import org.netbeans.modules.parsing.spi.indexing.Indexable;
import org.netbeans.modules.parsing.spi.indexing.Context;
import org.netbeans.modules.parsing.spi.indexing.support.IndexingSupport;
import org.openide.util.Exceptions;

/**
 * CustomIndexerFactory for XML files. * NOTE ON MIME TYPE: We use an empty
 * string for mimeType ("") and set position = 1 to bypass the strict MIME
 * filtering and caching logic of the NetBeans Indexing Engine. Explicitly using
 * "text/xml" often causes this indexer to be skipped if the internal indexing
 * system determines the file has already been processed by the standard XML
 * indexer or if there is a MIME type mismatch. * By using an empty mimeType, we
 * ensure the 'index' method is reliably called for all files, allowing us to
 * manually filter for MyBatis-specific XML files within the indexer
 * implementation.
 *
 * * @author th
 */
import org.openide.util.lookup.ServiceProvider;

@ServiceProvider(service = CustomIndexerFactory.class)
public class MyBatisIndexerFactory extends CustomIndexerFactory {

    public static int version = 14;
    public static String INDEXER_NAME = "MyBatisIndexer14";
    private static final Logger LOG = Logger.getLogger(MyBatisIndexerFactory.class.getName());

    @Override
    public CustomIndexer createIndexer() {
        return new MyBatisIndexer();

    }

    @Override
    public boolean scanStarted(Context context) {
        return true;
    }

    @Override
    public String getIndexerName() {
        return INDEXER_NAME;
    }

    @Override
    public int getIndexVersion() {
        return version;
    }

    @Override
    public boolean supportsEmbeddedIndexers() {
        return true;
    }

    @Override
    public void filesDeleted(Iterable<? extends Indexable> itrbl, Context cntxt) {
        if (itrbl == null || cntxt == null) {
            return;
        }
        try {
            IndexingSupport support = IndexingSupport.getInstance(cntxt);
            for (Indexable indexable : itrbl) {
                LOG.log(Level.INFO, "Deleting MyBatis index for file: {0} (root: {1})",
                        new Object[]{indexable.getRelativePath(), cntxt.getRoot()});
                support.removeDocuments(indexable);
            }
        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }
    }

    @Override
    public void filesDirty(Iterable<? extends Indexable> itrbl, Context cntxt) {

    }
}
