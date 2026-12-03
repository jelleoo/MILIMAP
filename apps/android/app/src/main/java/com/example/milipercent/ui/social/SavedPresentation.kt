package com.example.milipercent.ui.social

import com.example.milipercent.model.Benefit
import com.example.milipercent.model.GeoPoint
import com.example.milipercent.ui.BenefitListItem
import com.example.milipercent.ui.distanceKm

internal enum class SavedSort { DISTANCE, NAME }

/** Projection only: saved membership never depends on the discovery screen's filters or bounds. */
internal fun cloudSavedItems(benefits: List<Benefit>, favorites: Set<String>, origin: GeoPoint): List<BenefitListItem> =
    benefits.filter { it.id in favorites }.map { BenefitListItem(it, distanceKm(origin, it)) }

/** Do not drop ended/missing-coordinate records supplied by the existing account-specific path. */
internal fun savedPresentationItems(items: List<BenefitListItem>, sort: SavedSort): List<BenefitListItem> =
    items.sortedWith(if (sort == SavedSort.NAME) compareBy<BenefitListItem> { it.benefit.name }.thenBy { it.benefit.id }
    else compareBy<BenefitListItem> { it.distanceKm ?: Double.POSITIVE_INFINITY }.thenBy { it.benefit.name }.thenBy { it.benefit.id })
