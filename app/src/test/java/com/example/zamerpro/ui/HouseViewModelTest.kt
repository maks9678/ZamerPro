package com.example.zamerpro.ui

import com.example.zamerpro.model.MediaType
import com.example.zamerpro.testutil.FakeHouseMediaRepository
import com.example.zamerpro.testutil.FakeHouseRepository
import com.example.zamerpro.testutil.MainDispatcherRule
import com.example.zamerpro.ui.home.HouseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Логика вкладки «Объект»: описание, местоположение, фото и видео. */
class HouseViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val houses = FakeHouseRepository()
    private val media = FakeHouseMediaRepository()

    private fun test(block: (HouseViewModel) -> Unit) = runTest {
        val viewModel = HouseViewModel("h1", houses, media)
        // StateFlow с WhileSubscribed обновляются только при наличии подписчика
        val collectors = listOf(
            launch(Dispatchers.Unconfined) { viewModel.houseWithRooms.collect() },
            launch(Dispatchers.Unconfined) { viewModel.media.collect() },
        )
        block(viewModel)
        collectors.forEach { it.cancel() }
    }

    @Test
    fun `blank description is stored as null`() = test { viewModel ->
        viewModel.updateDescription("Двушка, 3 этаж")
        assertEquals("Двушка, 3 этаж", houses.house.value?.description)

        viewModel.updateDescription("   ")
        assertNull(houses.house.value?.description)
    }

    @Test
    fun `location can be set and cleared`() = test { viewModel ->
        viewModel.updateLocation(55.75, 37.61)
        assertTrue(houses.house.value!!.hasLocation)

        viewModel.clearLocation()
        assertFalse(houses.house.value!!.hasLocation)
    }

    @Test
    fun `media is added and deleted`() = test { viewModel ->
        viewModel.addMedia("content://photo", MediaType.PHOTO)
        val added = viewModel.media.value.single()
        assertEquals(MediaType.PHOTO, added.type)

        viewModel.deleteMedia(added)
        assertTrue(viewModel.media.value.isEmpty())
    }
}
