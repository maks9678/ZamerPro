package com.example.zamerpro.ui.report

import android.app.Application
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.zamerpro.data.HouseRepository
import com.example.zamerpro.data.MaterialsRepository
import com.example.zamerpro.data.WorkRepository
import com.example.zamerpro.di.Result
import com.example.zamerpro.di.safeCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface HouseReportIntent {
    data object SharePdf : HouseReportIntent
}

sealed interface HouseReportEffect {
    data class SharePdf(val uri: Uri, val fileName: String) : HouseReportEffect
    data class ShowMessage(val message: String) : HouseReportEffect
}

class HouseReportViewModel(
    private val application: Application,
    private val houseId: String,
    private val houseRepository: HouseRepository,
    private val materialsRepository: MaterialsRepository,
    private val workRepository: WorkRepository,
    private val pdfReportGenerator: PdfReportGenerator = PdfReportGenerator(),
) : ViewModel() {

    private val _effects = Channel<HouseReportEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    fun onIntent(intent: HouseReportIntent) {
        when (intent) {
            HouseReportIntent.SharePdf -> generateAndShare()
        }
    }

    private fun generateAndShare() {
        viewModelScope.launch {
            when (val result = safeCall { buildPdf() }) {
                is Result.Success -> _effects.send(
                    HouseReportEffect.SharePdf(result.data.first, result.data.second)
                )
                is Result.Error -> _effects.send(
                    HouseReportEffect.ShowMessage(
                        result.throwable.message ?: "Не удалось создать PDF"
                    )
                )
                Result.Loading -> Unit
            }
        }
    }

    private suspend fun buildPdf(): Pair<Uri, String> {
        val houseWithRooms = houseRepository.getHousesWithRooms(houseId).first()
            ?: error("Объект не найден")
        val house = houseWithRooms.house
        val materials = materialsRepository.getHouseMaterials(houseId).first()
        val works = workRepository.getHouseWorks(houseId).first()
        val safeName = house.name.replace(Regex("[^\\p{L}\\p{Nd}]+"), "_").ifBlank { "object" }
        val fileName = "ZamerPro_${safeName}.pdf"
        val dir = File(application.cacheDir, "reports")
        val file = File(dir, fileName)
        withContext(Dispatchers.IO) {
            pdfReportGenerator.generate(
                outputFile = file,
                data = HouseReportData(
                    house = house,
                    rooms = houseWithRooms.rooms,
                    materials = materials,
                    works = works,
                )
            )
        }
        val uri = FileProvider.getUriForFile(
            application,
            "${application.packageName}.fileprovider",
            file
        )
        return uri to fileName
    }
}
