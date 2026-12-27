package com.example.zamerpro.ui.report

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.zamerpro.model.House
import com.example.zamerpro.model.HouseWithRooms
import com.example.zamerpro.model.Material
import com.example.zamerpro.model.Room
import com.example.zamerpro.model.Supplies
import com.example.zamerpro.model.Work
import com.example.zamerpro.domain.calculateMaterialQuantity
import com.example.zamerpro.domain.calculateWorkAmount
import com.example.zamerpro.domain.formatSize
import com.example.zamerpro.domain.materialUnitLabel
import com.example.zamerpro.domain.workMultiplierLabel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HouseReportData(
    val house: House,
    val rooms: List<Room>,
    val materials: List<Material>,
    val works: List<Work>,
)

class PdfReportGenerator {

    fun generate(outputFile: File, data: HouseReportData): File {
        outputFile.parentFile?.mkdirs()
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val titlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 18f
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 13f
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            textSize = 11f
            isAntiAlias = true
        }
        val smallPaint = Paint().apply {
            textSize = 10f
            isAntiAlias = true
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var y = margin

        fun newPage() {
            document.finishPage(page)
            pageNumber += 1
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = document.startPage(pageInfo)
            canvas = page.canvas
            y = margin
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - margin) {
                newPage()
            }
        }

        fun line(text: String, paint: Paint, extra: Float = 16f) {
            // Длинные строки переносим, чтобы они не обрезались краем листа
            var rest = text
            do {
                val fit = paint.breakText(rest, true, pageWidth - margin * 2, null).coerceAtLeast(1)
                val space = if (fit < rest.length) rest.lastIndexOf(' ', fit) else -1
                val cut = if (space > 0) space else minOf(fit, rest.length)
                ensureSpace(extra)
                canvas.drawText(rest.substring(0, cut), margin, y, paint)
                y += extra
                rest = rest.substring(cut).trimStart()
            } while (rest.isNotEmpty())
        }

        val house = data.house
        val totals = HouseWithRooms(house, data.rooms)
        val date = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("ru")).format(Date())
        line("ZamerPro — отчёт по объекту", titlePaint, 24f)
        line(house.name.replaceFirstChar { it.uppercase() }, headingPaint, 20f)
        line("Дата: $date", bodyPaint)
        line("Площадь стен: ${formatSize(totals.totalWallArea)} м²", bodyPaint)
        line("Метраж проёмов: ${formatSize(totals.totalFootage)} м", bodyPaint)
        line("Количество окон: ${totals.totalQuantityWindows}", bodyPaint)

        if (data.rooms.isNotEmpty()) {
            y += 8f
            line("Комнаты", headingPaint, 20f)
            data.rooms.forEach { room ->
                line(
                    "• ${room.name}: стены ${"%.1f".format(Locale.US, room.netWallArea)} м², " +
                        "метраж ${"%.1f".format(Locale.US, room.netFootage)} м",
                    smallPaint,
                    14f
                )
            }
        }

        y += 8f
        line("Материалы", headingPaint, 20f)
        if (data.materials.isEmpty()) {
            line("Нет материалов", bodyPaint)
        } else {
            line("Название / расход / кол-во", smallPaint, 14f)
            data.materials.forEach { material ->
                val qty = calculateMaterialQuantity(material, totals)
                line(
                    "${material.name}  |  ${material.intake} / ${materialUnitLabel(material.unit)}  |  $qty",
                    bodyPaint
                )
            }
        }

        y += 8f
        line("Стоимость работ", headingPaint, 20f)
        var worksTotal = 0
        if (data.works.isEmpty()) {
            line("Нет работ", bodyPaint)
        } else {
            data.works.forEach { work ->
                val amount = calculateWorkAmount(work, totals)
                worksTotal += amount
                line(
                    "${work.name}: ${work.priceWork} ₽ × ${workMultiplierLabel(work, totals)} = $amount ₽",
                    bodyPaint
                )
            }
        }
        line("Сумма по работам: $worksTotal ₽", headingPaint, 18f)

        y += 8f
        line("Расходники", headingPaint, 20f)
        val supplies: List<Supplies> = house.listSupplies
        if (supplies.isEmpty()) {
            line("Нет расходников", bodyPaint)
        } else {
            supplies.forEach { item ->
                line("${item.name}: ${item.price} ₽", bodyPaint)
            }
        }
        val suppliesTotal = supplies.sumOf { it.price }
        line("Сумма по расходникам: $suppliesTotal ₽", headingPaint, 18f)
        line("Итого за объект: ${worksTotal + suppliesTotal} ₽", titlePaint, 24f)

        document.finishPage(page)
        FileOutputStream(outputFile).use { document.writeTo(it) }
        document.close()
        return outputFile
    }
}
