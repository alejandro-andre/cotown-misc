import powerbi from "powerbi-visuals-api";
import "./../style/visual.less";

import IVisual = powerbi.extensibility.visual.IVisual;
import VisualConstructorOptions = powerbi.extensibility.visual.VisualConstructorOptions;
import VisualUpdateOptions = powerbi.extensibility.visual.VisualUpdateOptions;
import ISelectionId = powerbi.visuals.ISelectionId;
import ISelectionManager = powerbi.extensibility.ISelectionManager;
import DataView = powerbi.DataView;

export class Visual implements IVisual {
    private target: HTMLElement;
    private host: powerbi.extensibility.visual.IVisualHost;
    private selectionManager: ISelectionManager;
    private selectionIdsByKey: { [key: string]: ISelectionId } = {};

    constructor(options: VisualConstructorOptions) {
        this.target = options.element;
        this.host = options.host;
        this.selectionManager = this.host.createSelectionManager();
    }

    public update(options: VisualUpdateOptions): void {
        const dataView: DataView = options.dataViews[0];
        const matrix = dataView?.matrix;
        const rows = matrix?.rows?.root?.children;
        const columns = matrix?.columns?.root?.children;
        if (!rows || !columns) return;

        this.selectionIdsByKey = {};
        let html = '<table class="matrix-table">';
        html += '<tr><th></th>';
        for (const col of columns) {
            html += `<th>${col.value}</th>`;
        }
        html += '</tr>';

        for (let i = 0; i < rows.length; i++) {
            html += `<tr><td>${rows[i].value}</td>`;
            let j = 0;
            while (j < columns.length) {
                const col = columns[j];
                const cell = rows[i].children?.[j];
                const value = cell?.values?.[0] ?? "";

                let colspan = 1;
                while (
                    j + colspan < columns.length &&
                    rows[i].children?.[j + colspan]?.values?.[0] === value
                ) {
                    colspan++;
                }

                const rowNode = rows[i];
                const selectionId = this.host.createSelectionIdBuilder()
                    .withMatrixNode(rowNode, [])
                    .withMatrixNode(col, [])
                    .createSelectionId();

                const key = selectionId.getKey();
                this.selectionIdsByKey[key] = selectionId;

                html += `<td colspan="${colspan}" 
                            data-selection="${key}" 
                            class="matrix-cell">${value}</td>`;
                j += colspan;
            }
            html += '</tr>';
        }

        html += '</table>';
        this.target.innerHTML = html;

        document.querySelectorAll("[data-selection]").forEach(cell => {
            cell.addEventListener("click", (event) => {
                const key = (event.currentTarget as HTMLElement).dataset.selection;
                if (key && this.selectionIdsByKey[key]) {
                    const selectionId = this.selectionIdsByKey[key];
                    this.selectionManager.select(selectionId, (event as MouseEvent).ctrlKey);
                }
            });
        });
    }
}