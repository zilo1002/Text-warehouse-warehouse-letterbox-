package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.R

/** 贴纸 categories (assets/stickers/<key>/NN.webp) with their names; kept free of Android classes for tests. */
val StickerCategories: List<Pair<String, Int>> = listOf(
    "stationery" to R.string.sticker_cat_stationery,
    "cat" to R.string.sticker_cat_cat,
    "sky" to R.string.sticker_cat_sky,
    "sweets" to R.string.sticker_cat_sweets,
    "plants" to R.string.sticker_cat_plants,
    // 2.1.0: four more sets; categories only ever append (placed stickers store "category/NN").
    "post" to R.string.sticker_cat_post,
    "animals" to R.string.sticker_cat_animals,
    "holiday" to R.string.sticker_cat_holiday,
    "cyber" to R.string.sticker_cat_cyber,
)
