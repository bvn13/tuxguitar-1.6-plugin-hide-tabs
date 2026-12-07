package io.github.bvn13.tuxguitar.hidetabs;

import org.herac.tuxguitar.app.TuxGuitar;
import org.herac.tuxguitar.app.view.component.tab.Tablature;
import org.herac.tuxguitar.app.view.component.table.TGTableViewer;
import org.herac.tuxguitar.editor.TGEditorManager;
import org.herac.tuxguitar.editor.event.TGRedrawEvent;
import org.herac.tuxguitar.editor.util.TGSyncProcessLocked;
import org.herac.tuxguitar.event.TGEventListener;
import org.herac.tuxguitar.graphics.control.TGLayout;
import org.herac.tuxguitar.graphics.control.TGLayoutHorizontal;
import org.herac.tuxguitar.graphics.control.TGLayoutVertical;
import org.herac.tuxguitar.util.TGContext;
import org.herac.tuxguitar.util.plugin.TGPlugin;

public final class HideTabsPlugin implements TGPlugin {
    private ScoreVisibility visibility;
    private VisibilityColumn column;
    private TGEventListener redrawListener;

    @Override
    public String getModuleId() {
        return "tuxguitar-hide-tabs";
    }

    @Override
    public void connect(TGContext context) {
        if (visibility != null) {
            return;
        }

        visibility = new ScoreVisibility();
        TGEditorManager editor = TGEditorManager.getInstance(context);
        Tablature tablature = TuxGuitar.getInstance().getTablatureEditor().getTablature();
        TGTableViewer viewer = TGTableViewer.getInstance(context);

        TGSyncProcessLocked refresh = new TGSyncProcessLocked(context, () -> {
            if (column != null) {
                column.attach(viewer.getTable());
                if (refreshLayout(tablature)) {
                    editor.redraw();
                }
            }
        });

        column = new VisibilityColumn(visibility, (track, shown) ->
            new TGSyncProcessLocked(context, () -> {
                if (visibility != null) {
                    visibility.setVisible(track, shown);
                    refreshLayout(tablature);
                    editor.redraw();
                }
            }).process()
        );

        redrawListener = event -> {
            if (Integer.valueOf(TGRedrawEvent.NORMAL).equals(
                    event.getAttribute(TGRedrawEvent.PROPERTY_REDRAW_MODE))) {
                refresh.process();
            }
        };

        column.attach(viewer.getTable());
        editor.addRedrawListener(redrawListener);
        editor.redraw();
    }

    @Override
    public void disconnect(TGContext context) {
        if (visibility == null) {
            return;
        }

        TGEditorManager editor = TGEditorManager.getInstance(context);
        editor.removeRedrawListener(redrawListener);
        column.dispose();
        column = null;
        visibility = null;
        redrawListener = null;
        Tablature tablature = TuxGuitar.getInstance().getTablatureEditor().getTablature();
        if (ScoreVisibility.isFiltered(tablature.getViewLayout())) {
            TGLayout layout = tablature.getViewLayout();
            tablature.setViewLayout(layout.getMode() == TGLayout.MODE_VERTICAL
                ? new TGLayoutVertical(tablature, layout.getStyle())
                : new TGLayoutHorizontal(tablature, layout.getStyle()));
            tablature.updateTablature();
        }
        editor.redraw();
    }

    private boolean refreshLayout(Tablature tablature) {
        TGLayout layout = tablature.getViewLayout();
        if (visibility.hasHiddenTracks() && !ScoreVisibility.isFiltered(layout)) {
            tablature.setViewLayout(visibility.wrap(tablature, layout));
            tablature.updateTablature();
            return true;
        }
        return false;
    }
}
