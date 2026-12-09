// Client-side "Export PDF": clone one report area into a #print-root that globals.css shows alone
// under @media print, then open the browser's print dialog (choose "Save as PDF").
// Nothing is sent to the server; the PDF contains exactly the data already loaded on the page.
// Elements marked data-print-hide (filters, pagination, row actions) are removed from the copy.
export function printArea(source: Element | null, header?: string) {
  if (!source) return;
  document.getElementById("print-root")?.remove();
  const root = document.createElement("div");
  root.id = "print-root";
  if (header) {
    const line = document.createElement("p");
    line.className = "print-header";
    line.textContent = header;
    root.appendChild(line);
  }
  const copy = source.cloneNode(true) as Element;
  copy.querySelectorAll("[data-print-hide]").forEach((element) => element.remove());
  root.appendChild(copy);
  document.body.appendChild(root);
  const cleanup = () => {
    root.remove();
    window.removeEventListener("afterprint", cleanup);
  };
  window.addEventListener("afterprint", cleanup);
  window.print();
}
