"use client";

import { PrinterIcon } from "@phosphor-icons/react";
import { Button } from "@/components/ui/button";
import { useI18n } from "@/i18n/provider";
import { formatDateTime } from "@/i18n/formatters";
import { printArea } from "@/lib/print-area";

// Prints the element with id `targetId` through the browser's print dialog ("Save as PDF").
export function ExportPdfButton({ targetId, title }: { targetId: string; title: string }) {
  const { locale, t } = useI18n();
  function exportPdf() {
    const generated = formatDateTime(new Date(), locale, { dateStyle: "medium", timeStyle: "short", timeZone: "Asia/Ho_Chi_Minh" });
    printArea(document.getElementById(targetId), `OfficeHours · ${title} · ${t("export.generated")} ${generated} (${t("export.vietnamTime")})`);
  }
  return (
    <Button variant="outline" type="button" className="h-9 w-fit" data-print-hide title={t("export.pdfHint")} onClick={exportPdf}>
      <PrinterIcon className="h-4 w-4" weight="bold" aria-hidden />
      {t("export.pdf")}
    </Button>
  );
}
