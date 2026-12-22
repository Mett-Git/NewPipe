package org.schabi.newpipe.info_list.holder;

import android.view.ViewGroup;

import org.schabi.newpipe.R;
import org.schabi.newpipe.info_list.InfoItemBuilder;

/** Uno Short: anteprima verticale, in griglia (scheda Shorts) o in mezzo agli altri video. */
public class StreamShortInfoItemHolder extends StreamInfoItemHolder {
    public StreamShortInfoItemHolder(final InfoItemBuilder infoItemBuilder, final ViewGroup parent,
                                     final boolean grid) {
        super(infoItemBuilder, grid ? R.layout.list_stream_short_grid_item
                : R.layout.list_stream_short_item, parent);
    }
}
