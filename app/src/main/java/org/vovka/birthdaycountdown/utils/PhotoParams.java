/*
 * *
 *  * Created by Vladimir Belov on 03.12.2026, 01:42
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 03.12.2026, 01:41
 *
 */

package org.vovka.birthdaycountdown.utils;

import androidx.annotation.NonNull;

/**
 * Результат расчёта параметров фото для виджетов.
 * Используется как в провайдерах данных виджетов, так и в активности настройки.
 */
public class PhotoParams {
    /** Размер стороны фото в пикселях (0 = фото отключены) */
    public final int sidePx;

    /** Радиус скругления углов */
    public final int roundingFactor;

    /** Показывать ли фото в виджете */
    public final boolean showPhotos;

    /** Бюджет памяти на все фото (байты) */
    public final long budgetBytes;

    /** Желаемый размер фото до учёта бюджета (пиксели) */
    public final int desiredPx;

    /** Максимальный размер по бюджету (пиксели) */
    public final int maxByBudgetPx;

    /** Количество событий */
    public final int itemCount;
    /** Расчёт до максимально возможного размера (ограниченного только бюджетом и потолком 300px) */
    public final boolean isAuto;

    public PhotoParams(int sidePx, int roundingFactor, boolean showPhotos, long budgetBytes,
                       int desiredPx, int maxByBudgetPx, int itemCount, boolean isAuto) {
        this.sidePx = sidePx;
        this.roundingFactor = roundingFactor;
        this.showPhotos = showPhotos;
        this.budgetBytes = budgetBytes;
        this.desiredPx = desiredPx;
        this.maxByBudgetPx = maxByBudgetPx;
        this.itemCount = itemCount;
        this.isAuto = isAuto;
    }

    /**
     * Проверяет, будет ли фото уменьшено из-за бюджета
     */
    public boolean isConstrainedByBudget() {
        return showPhotos && maxByBudgetPx < desiredPx && !isAuto;
    }

    @NonNull
    @Override
    public String toString() {
        return "PhotoParams{" +
                "side=" + sidePx +
                ", desired=" + desiredPx +
                ", maxByBudget=" + maxByBudgetPx +
                ", budget=" + budgetBytes +
                ", items=" + itemCount +
                ", showPhotos=" + showPhotos +
                ", isAuto=" + isAuto +
                '}';
    }
}
