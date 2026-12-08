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

import org.openide.util.lookup.ServiceProvider;

/**
 * 
 * @author th
 */
@ServiceProvider(service = CustomIndexerFactory.class)
public class MyBatisIndexerFactory extends CustomIndexerFactory {
    
    /**
     * 
     */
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
        return IndexUtil.INDEXER_NAME;
    }

    @Override
    public int getIndexVersion() {
        return IndexUtil.version;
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
