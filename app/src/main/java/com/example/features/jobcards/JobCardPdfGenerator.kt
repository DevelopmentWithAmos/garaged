package com.example.features.jobcards

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreInspectionTemplate
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreJobEstimate
import com.example.data.models.FirestoreJobInspection
import com.example.data.models.FirestoreVehicle
import com.example.features.rbac.formatTimestamp
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

object JobCardPdfGenerator {

    private const val PAGE_W = 595 // A4 @ 72dpi
    private const val PAGE_H = 842
    private const val MARGIN = 36f

    /**
     * Renders a clean, printable A4 Job Card PDF strictly from stored Firestore data.
     * Never adds fabricated signatures or unconfirmed approvals.
     */
    fun generatePdf(
        context: Context,
        garage: FirestoreGarage,
        job: FirestoreJobCard,
        vehicle: FirestoreVehicle?,
        latestInspection: FirestoreJobInspection?,
        latestEstimate: FirestoreJobEstimate?,
        template: FirestoreInspectionTemplate,
        includeFinancials: Boolean
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "jobcard_pdfs").apply { mkdirs() }
        val safeName = job.effectiveJobCardNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(dir, "$safeName.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val navy = Color.rgb(20, 45, 78)
        val blue = Color.rgb(37, 99, 235)
        val textMain = Color.rgb(23, 32, 51)
        val textSub = Color.rgb(113, 128, 150)
        val border = Color.rgb(229, 234, 242)
        val bgTint = Color.rgb(245, 248, 255)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = blue
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMain
            textSize = 10f
        }
        val boldBody = Paint(bodyPaint).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSub
            textSize = 8.5f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgTint
            style = Paint.Style.FILL
        }

        var y = MARGIN

        // Top Header Band
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + 66f), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_W - MARGIN, y + 66f), 8f, 8f, linePaint)
        canvas.drawText(garage.garageName.ifBlank { "GarageFlow Workshop" }, MARGIN + 14f, y + 24f, titlePaint)
        canvas.drawText(
            listOf(garage.address, garage.city, garage.contactNumber).filter { it.isNotBlank() }.joinToString(" • ").take(78),
            MARGIN + 14f, y + 40f, subPaint
        )
        if (garage.gstin.isNotBlank()) {
            canvas.drawText("GSTIN: ${garage.gstin}", MARGIN + 14f, y + 54f, subPaint)
        }

        val rightX = PAGE_W - MARGIN - 14f
        boldBody.textAlign = Paint.Align.RIGHT
        subPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("JOB CARD", rightX, y + 22f, boldBody)
        canvas.drawText(job.effectiveJobCardNumber, rightX, y + 38f, Paint(titlePaint).apply {
            textSize = 13f
            color = blue
            textAlign = Paint.Align.RIGHT
        })
        canvas.drawText("Status: ${job.parsedStatus.label}", rightX, y + 54f, subPaint)
        boldBody.textAlign = Paint.Align.LEFT
        subPaint.textAlign = Paint.Align.LEFT
        y += 80f

        // Two-Column Customer & Vehicle Box
        val halfW = (PAGE_W - MARGIN * 2 - 12f) / 2f
        val leftRect = RectF(MARGIN, y, MARGIN + halfW, y + 86f)
        val rightRect = RectF(MARGIN + halfW + 12f, y, PAGE_W - MARGIN, y + 86f)
        canvas.drawRoundRect(leftRect, 6f, 6f, linePaint)
        canvas.drawRoundRect(rightRect, 6f, 6f, linePaint)

        canvas.drawText("CUSTOMER DETAILS", leftRect.left + 10f, y + 18f, sectionPaint)
        canvas.drawText(job.customerName.ifBlank { "Not linked" }, leftRect.left + 10f, y + 35f, boldBody)
        canvas.drawText("Phone: ${job.customerPhone.ifBlank { "N/A" }}", leftRect.left + 10f, y + 50f, bodyPaint)
        canvas.drawText("Email: ${job.customerEmail.ifBlank { "N/A" }}", leftRect.left + 10f, y + 64f, bodyPaint)
        canvas.drawText("Arrived: ${formatTimestamp(job.createdAt)}", leftRect.left + 10f, y + 78f, subPaint)

        canvas.drawText("VEHICLE DETAILS", rightRect.left + 10f, y + 18f, sectionPaint)
        canvas.drawText(job.vehicleReg.ifBlank { "N/A" }, rightRect.left + 10f, y + 35f, boldBody)
        canvas.drawText(
            job.vehicleMakeModel.ifBlank { vehicle?.effectiveDisplayModel ?: "Vehicle" },
            rightRect.left + 10f, y + 50f, bodyPaint
        )
        canvas.drawText(
            "Odometer: ${if (job.odometerReading > 0) "${job.odometerReading} km" else "Not recorded"}  •  Fuel: ${job.fuelLevel.ifBlank { "N/A" }}",
            rightRect.left + 10f, y + 64f, bodyPaint
        )
        canvas.drawText("Condition: ${job.vehicleCondition.ifBlank { "Standard check-in" }.take(38)}", rightRect.left + 10f, y + 78f, subPaint)
        y += 102f

        // Assignment row
        canvas.drawText("ASSIGNED TEAM & SCHEDULE", MARGIN, y, sectionPaint)
        y += 16f
        canvas.drawText(
            "Lead / Mechanics: ${job.effectiveMechanicDisplay}   •   Priority: ${job.priority}",
            MARGIN, y, bodyPaint
        )
        y += 14f
        if (job.assignedHelperNames.isNotEmpty()) {
            canvas.drawText("Helpers: ${job.assignedHelperNames.joinToString(", ")}", MARGIN, y, bodyPaint)
            y += 14f
        }
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
        y += 16f

        // Complaints
        canvas.drawText("CUSTOMER COMPLAINTS", MARGIN, y, sectionPaint)
        y += 16f
        val complaints = job.parsedComplaints
        if (complaints.isEmpty()) {
            canvas.drawText("No complaints recorded.", MARGIN, y, subPaint)
            y += 16f
        } else {
            complaints.take(8).forEachIndexed { idx, cmp ->
                val line = "${idx + 1}. [${cmp.priority}] ${cmp.category} — ${cmp.description}".take(96)
                canvas.drawText(line, MARGIN + 4f, y, bodyPaint)
                y += 14f
            }
        }
        y += 8f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
        y += 16f

        // Inspection summary
        canvas.drawText("INSPECTION & DIAGNOSIS", MARGIN, y, sectionPaint)
        y += 16f
        if (latestInspection == null) {
            canvas.drawText("Inspection not yet recorded.", MARGIN, y, subPaint)
            y += 16f
        } else {
            canvas.drawText("Findings: ${latestInspection.findings.ifBlank { "None noted" }.take(86)}", MARGIN + 4f, y, bodyPaint); y += 14f
            canvas.drawText("Diagnosis: ${latestInspection.diagnosis.ifBlank { "Pending" }.take(86)}", MARGIN + 4f, y, bodyPaint); y += 14f
            canvas.drawText("Recommended: ${latestInspection.recommendedRepairs.ifBlank { "None" }.take(82)}", MARGIN + 4f, y, bodyPaint); y += 14f
            canvas.drawText("Recorded by: ${latestInspection.inspectedByName}", MARGIN + 4f, y, subPaint); y += 16f
        }

        // Estimate Summary (strictly role-gated)
        if (includeFinancials && latestEstimate != null) {
            y += 4f
            canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
            y += 16f
            canvas.drawText("ESTIMATE SUMMARY (REV #${latestEstimate.revisionNumber} — ${latestEstimate.parsedStatus.label})", MARGIN, y, sectionPaint)
            y += 16f
            canvas.drawText(
                String.format(
                    Locale.US,
                    "Subtotal: ₹%.2f   |   Discount: ₹%.2f   |   Taxable: ₹%.2f   |   GST: ₹%.2f",
                    latestEstimate.subtotal, latestEstimate.totalDiscount, latestEstimate.taxableAmount, latestEstimate.gstAmount
                ),
                MARGIN + 4f, y, bodyPaint
            )
            y += 16f
            canvas.drawText(
                String.format(Locale.US, "Grand Total: ₹%.2f   |   Approved Amount: ₹%.2f", latestEstimate.grandTotal, job.approvedAmount),
                MARGIN + 4f, y, boldBody
            )
            y += 18f
        }

        // Terms & Blank Customer Acknowledgement Box (NO fabricated signatures!)
        val termsTop = (PAGE_H - 185f).coerceAtLeast(y + 18f)
        canvas.drawLine(MARGIN, termsTop, PAGE_W - MARGIN, termsTop, linePaint)
        canvas.drawText("TERMS & CONDITIONS", MARGIN, termsTop + 16f, sectionPaint)
        var ty = termsTop + 30f
        template.termsAndConditions.lines().take(5).forEach { line ->
            canvas.drawText(line.take(102), MARGIN, ty, subPaint)
            ty += 12f
        }

        val sigY = PAGE_H - 72f
        canvas.drawLine(MARGIN, sigY, MARGIN + 190f, sigY, linePaint)
        canvas.drawText("Customer Acknowledgement (Signature)", MARGIN, sigY + 13f, subPaint)

        canvas.drawLine(PAGE_W - MARGIN - 190f, sigY, PAGE_W - MARGIN, sigY, linePaint)
        canvas.drawText("Authorized Garage Representative", PAGE_W - MARGIN - 190f, sigY + 13f, subPaint)

        canvas.drawText("Generated from live GarageFlow record • ${job.effectiveJobCardNumber}", MARGIN, PAGE_H - 22f, subPaint)

        doc.finishPage(page)
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        outFile
    }

    fun sharePdf(context: Context, pdfFile: File, jobNumber: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "GarageFlow Job Card $jobNumber")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Job Card PDF"))
    }

    fun previewPdf(context: Context, pdfFile: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open Job Card PDF"))
    }

    fun printPdf(context: Context, pdfFile: File, jobNumber: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback?, extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled(); return
                }
                val info = PrintDocumentInfo.Builder("$jobNumber.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>?,
                destination: android.os.ParcelFileDescriptor?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                runCatching {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination!!.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                }.onSuccess {
                    callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                }.onFailure {
                    callback?.onWriteFailed(it.message)
                }
            }
        }
        printManager.print("GarageFlow $jobNumber", adapter, PrintAttributes.Builder().build())
    }
}
