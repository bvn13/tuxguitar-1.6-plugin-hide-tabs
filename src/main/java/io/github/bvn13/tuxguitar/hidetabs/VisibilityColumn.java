package io.github.bvn13.tuxguitar.hidetabs;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

import org.herac.tuxguitar.app.view.component.table.TGTable;
import org.herac.tuxguitar.app.view.component.table.TGTableBodyLayout;
import org.herac.tuxguitar.app.view.component.table.TGTableHeaderLabel;
import org.herac.tuxguitar.app.view.component.table.TGTableRow;
import org.herac.tuxguitar.app.view.component.table.TGTableRowLayout;
import org.herac.tuxguitar.song.models.TGSong;
import org.herac.tuxguitar.song.models.TGTrack;
import org.herac.tuxguitar.ui.layout.UITableLayout;
import org.herac.tuxguitar.ui.resource.UIRectangle;
import org.herac.tuxguitar.ui.resource.UISize;
import org.herac.tuxguitar.ui.widget.UICheckBox;
import org.herac.tuxguitar.ui.widget.UIControl;
import org.herac.tuxguitar.ui.widget.UILabel;
import org.herac.tuxguitar.ui.widget.UILayoutContainer;

final class VisibilityColumn {
    private static final Pattern LINE_BREAK = Pattern.compile("\\h*\\R\\h*");

    private final ScoreVisibility visibility;
    private final BiConsumer<TGTrack, Boolean> onToggle;
    private final Map<TGTableRow, Cell> cells = new HashMap<>();
    private TGTable table;
    private TGTableHeaderLabel header;
    private int columnIndex;

    VisibilityColumn(ScoreVisibility visibility, BiConsumer<TGTrack, Boolean> onToggle) {
        this.visibility = visibility;
        this.onToggle = onToggle;
    }

    void attach(TGTable currentTable) {
        if (table == currentTable || currentTable == null || currentTable.getControl().isDisposed()) {
            return;
        }

        dispose();
        table = currentTable;
        addHeader();
        table.getRowControl().setLayout(new TGTableBodyLayout() {
            @Override
            public void computeChildrenPackedSize(UILayoutContainer container) {
                // Install each cell before the first measurement of newly opened tracks.
                bindRows(table.getViewer().getEditor().getTablature().getSong());
                // Measure natural heights instead of retaining the previous pass's maximum.
                for (UIControl row : container.getChildren()) {
                    set(row, PACKED_HEIGHT, null);
                }
                super.computeChildrenPackedSize(container);
            }
        });
        resizeTable();
    }

    private void bindRows(TGSong song) {
        cells.keySet().removeIf(row -> row.getControl().isDisposed());
        for (int index = 0; index < table.getRowCount(); index++) {
            Cell cell = cells.computeIfAbsent(table.getRow(index), Cell::new);
            cell.track = index < song.countTracks() ? song.getTrack(index) : null;
            boolean enabled = cell.track != null;
            boolean selected = enabled && visibility.isVisible(cell.track);
            if (cell.checkBox.isEnabled() != enabled) {
                cell.checkBox.setEnabled(enabled);
            }
            if (cell.checkBox.isSelected() != selected) {
                cell.checkBox.setSelected(selected);
            }
        }
    }

    private void resizeTable() {
        // Re-run the stock auto-sizing after installing or removing the row layouts.
        table.getViewer().fireUpdate(true);
        table.getViewer().redraw();
    }

    private void addHeader() {
        UITableLayout layout = (UITableLayout) table.getColumnControl().getLayout();
        columnIndex = (Integer) layout.get(table.getColumnSoloMute().getControl(), UITableLayout.COL) + 1;
        shiftColumns(layout, columnIndex, 1);
        header = new TGTableHeaderLabel(table);
        header.setTitle("Score");
        layout.set(header.getControl(), 1, columnIndex, UITableLayout.ALIGN_FILL,
            UITableLayout.ALIGN_FILL, false, false, 1, 1, null, null, 0f);
    }

    private void shiftColumns(UITableLayout layout, int firstColumn, int offset) {
        for (UIControl control : table.getColumnControl().getChildren()) {
            int index = layout.get(control, UITableLayout.COL);
            if (index >= firstColumn) {
                layout.set(control, UITableLayout.COL, index + offset);
            }
        }
    }

    void dispose() {
        if (table != null && !table.getControl().isDisposed()) {
            cells.values().forEach(Cell::dispose);
            table.getRowControl().setLayout(new TGTableBodyLayout());
            header.getControl().dispose();
            shiftColumns((UITableLayout) table.getColumnControl().getLayout(), columnIndex + 1, -1);
            resizeTable();
        }
        cells.clear();
        header = null;
        table = null;
    }

    private final class Cell {
        private final TGTableRow row;
        private final UICheckBox checkBox;
        private final UILabel nameLabel;
        private TGTrack track;

        Cell(TGTableRow row) {
            this.row = row;
            nameLabel = row.getName().getControl().getChildren().stream()
                .filter(UILabel.class::isInstance).map(UILabel.class::cast).findFirst().orElseThrow();
            checkBox = table.getUIFactory().createCheckBox(row.getControl());
            table.appendListeners(checkBox);
            checkBox.addSelectionListener(event -> {
                if (track != null) {
                    onToggle.accept(track, checkBox.isSelected());
                }
            });
            row.getControl().setLayout(new TGTableRowLayout(row) {
                @Override
                public void computeChildrenPackedSize(UILayoutContainer container) {
                    // Imported track names can contain indentation and blank lines.
                    // Normalize only the table label before SWT measures it.
                    String text = nameLabel.getText();
                    String singleLine = LINE_BREAK.matcher(text.strip()).replaceAll(" ");
                    if (!text.equals(singleLine)) {
                        nameLabel.setText(singleLine);
                    }
                    super.computeChildrenPackedSize(container);
                }

                @Override
                public UISize getComputedPackedSize(UILayoutContainer container) {
                    // TuxGuitar uses the tallest cell as the height of every track row.
                    float stockRowHeight = 0;
                    for (UIControl control : container.getChildren()) {
                        if (control != checkBox) {
                            stockRowHeight = Math.max(stockRowHeight, control.getPackedSize().getHeight());
                        }
                    }
                    return new UISize(0, stockRowHeight);
                }

                @Override
                public void setBounds(UILayoutContainer container, UIRectangle bounds) {
                    super.setBounds(container, bounds);
                    UIRectangle columnBounds = header.getControl().getBounds();
                    UISize preferred = checkBox.getPackedSize();
                    float width = Math.min(preferred.getWidth(), columnBounds.getWidth());
                    float height = Math.min(preferred.getHeight(), bounds.getHeight());
                    float x = columnBounds.getX() + (columnBounds.getWidth() - width) / 2;
                    float y = (bounds.getHeight() - height) / 2;
                    checkBox.setBounds(new UIRectangle(x, y, width, height));
                }
            });
        }

        void dispose() {
            if (!row.getControl().isDisposed()) {
                row.getControl().setLayout(new TGTableRowLayout(row));
                checkBox.dispose();
            }
        }
    }
}
