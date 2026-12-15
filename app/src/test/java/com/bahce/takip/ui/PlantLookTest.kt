package com.bahce.takip.ui

import com.bahce.takip.data.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlantLookTest {

    @Test
    fun `gerçek bitkide biçim kategoriden gelir`() {
        assertEquals(PlantShape.TREE, plantLook(Category.AGAC, "Gül").shape)
        assertEquals(PlantShape.FLOWER, plantLook(Category.CICEK, "Zeytin").shape)
        assertEquals(PlantShape.VEGETABLE, plantLook(Category.BOSTAN, "Lavanta").shape)
    }

    @Test
    fun `harici bitkide biçim addan tahmin edilir`() {
        assertEquals(PlantShape.TREE, plantLook(null, null, "Limon").shape)
        assertEquals(PlantShape.VEGETABLE, plantLook(null, "Domates", "Balkon domatesi").shape)
        assertEquals(PlantShape.FLOWER, plantLook(null, "Hydrangea", "Ortanca").shape)
        assertEquals(PlantShape.FLOWER, plantLook(null, null, "Bilinmeyen bitki").shape)
    }

    @Test
    fun `türkçe büyük harfli adlar da tanınır`() {
        // "İNCİR" Türkçe kurallarla "incir" olur (varsayılan küçültmede "i̇ncir" olurdu)
        assertEquals(PlantShape.TREE, plantLook(null, null, "İNCİR").shape)
        assertEquals(plantLook(null, null, "incir").accent, plantLook(null, null, "İNCİR").accent)
    }

    @Test
    fun `meyvesi olan ağaçta vurgu rengi var, bilinmeyen ağaçta yok`() {
        assertNotNull(plantLook(Category.AGAC, "Elma", "Bodur elma").accent)
        assertNull(plantLook(Category.AGAC, "Ihlamur", "Kapı önü").accent)
    }

    @Test
    fun `aynı adlı çiçek hep aynı rengi alır`() {
        assertEquals(plantLook(null, null, "Mor çiçek").accent, plantLook(null, null, "Mor çiçek").accent)
    }
}
