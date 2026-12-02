package at.esque.kafka.controls;

import javafx.scene.control.TableCell;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TableView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseDragEvent;
import javafx.scene.input.MouseEvent;

public class CellRangeSelectionHandler<T> {
    private final TableView<T> tableView;
    private TablePosition<T, ?> selectionAnchor;
    private TablePosition<T, ?> dragStartCell;
    private boolean draggingSelection;

    public CellRangeSelectionHandler(TableView<T> tableView) {
        this.tableView = tableView;
        this.tableView.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                draggingSelection = false;
                dragStartCell = null;
            }
        });
    }

    public <V> TableCell<T, V> createDefaultSelectableCell() {
        TableCell<T, V> tableCell = new TableCell<T, V>() {
            @Override
            protected void updateItem(V item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        };
        installCellRangeSelectionHandlers(tableCell);
        return tableCell;
    }

    public void installCellRangeSelectionHandlers(TableCell<T, ?> tableCell) {
        tableCell.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            if (event.getButton() != MouseButton.PRIMARY || event.getClickCount() != 2 || tableCell.isEmpty()) {
                return;
            }
            boolean keepCurrentSelection = event.isControlDown() || event.isShortcutDown();
            selectWholeRow(tableCell.getIndex(), keepCurrentSelection);
            selectionAnchor = new TablePosition<>(tableView, tableCell.getIndex(), tableCell.getTableColumn());
            draggingSelection = false;
            dragStartCell = null;
            event.consume();
        });

        tableCell.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.getButton() != MouseButton.PRIMARY || tableCell.isEmpty()) {
                return;
            }
            if (event.getClickCount() > 1) {
                return;
            }

            tableView.requestFocus();
            TablePosition<T, ?> cellPosition = new TablePosition<>(tableView, tableCell.getIndex(), tableCell.getTableColumn());
            dragStartCell = cellPosition;
            draggingSelection = true;

            if (event.isShiftDown() && selectionAnchor != null && selectionAnchor.getTableColumn() != null) {
                selectCellRectangle(selectionAnchor, cellPosition, event.isControlDown() || event.isShortcutDown());
            } else if (event.isControlDown() || event.isShortcutDown()) {
                if (tableView.getSelectionModel().isSelected(cellPosition.getRow(), cellPosition.getTableColumn())) {
                    tableView.getSelectionModel().clearSelection(cellPosition.getRow(), cellPosition.getTableColumn());
                } else {
                    tableView.getSelectionModel().select(cellPosition.getRow(), cellPosition.getTableColumn());
                }
                selectionAnchor = cellPosition;
            } else {
                tableView.getSelectionModel().clearSelection();
                tableView.getSelectionModel().select(cellPosition.getRow(), cellPosition.getTableColumn());
                selectionAnchor = cellPosition;
            }

            event.consume();
        });

        tableCell.addEventFilter(MouseEvent.DRAG_DETECTED, event -> {
            if (draggingSelection && dragStartCell != null && !tableCell.isEmpty()) {
                tableCell.startFullDrag();
                event.consume();
            }
        });

        tableCell.addEventFilter(MouseDragEvent.MOUSE_DRAG_ENTERED, event -> {
            if (!draggingSelection || dragStartCell == null || tableCell.isEmpty() || !event.isPrimaryButtonDown()) {
                return;
            }
            TablePosition<T, ?> cellPosition = new TablePosition<>(tableView, tableCell.getIndex(), tableCell.getTableColumn());
            selectCellRectangle(dragStartCell, cellPosition, false);
            event.consume();
        });
    }

    private void selectCellRectangle(TablePosition<T, ?> firstCell, TablePosition<T, ?> secondCell, boolean keepCurrentSelection) {
        int firstColumnIndex = tableView.getVisibleLeafIndex(firstCell.getTableColumn());
        int secondColumnIndex = tableView.getVisibleLeafIndex(secondCell.getTableColumn());
        if (firstColumnIndex < 0 || secondColumnIndex < 0) {
            return;
        }
        int minRow = Math.min(firstCell.getRow(), secondCell.getRow());
        int maxRow = Math.max(firstCell.getRow(), secondCell.getRow());
        int minColumn = Math.min(firstColumnIndex, secondColumnIndex);
        int maxColumn = Math.max(firstColumnIndex, secondColumnIndex);

        if (!keepCurrentSelection) {
            tableView.getSelectionModel().clearSelection();
        }

        for (int row = minRow; row <= maxRow; row++) {
            for (int column = minColumn; column <= maxColumn; column++) {
                tableView.getSelectionModel().select(row, tableView.getVisibleLeafColumn(column));
            }
        }
    }

    private void selectWholeRow(int row, boolean keepCurrentSelection) {
        if (row < 0 || row >= tableView.getItems().size()) {
            return;
        }
        if (!keepCurrentSelection) {
            tableView.getSelectionModel().clearSelection();
        }
        for (int column = 0; column < tableView.getVisibleLeafColumns().size(); column++) {
            tableView.getSelectionModel().select(row, tableView.getVisibleLeafColumn(column));
        }
    }
}
