/*
 * *
 *  * Created by Vladimir Belov on 01.12.2026, 16:17
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 01.12.2026, 09:06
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

    public PhotoParams(int sidePx, int roundingFactor, boolean showPhotos,
                       long budgetBytes, int desiredPx, int maxByBudgetPx, int itemCount) {
        this.sidePx = sidePx;
        this.roundingFactor = roundingFactor;
        this.showPhotos = showPhotos;
        this.budgetBytes = budgetBytes;
        this.desiredPx = desiredPx;
        this.maxByBudgetPx = maxByBudgetPx;
        this.itemCount = itemCount;
    }

    /**
     * Проверяет, будет ли фото уменьшено из-за бюджета
     */
    public boolean isConstrainedByBudget() {
        return showPhotos && maxByBudgetPx < desiredPx;
    }

    /**
     * Процент от желаемого размера (100 = без уменьшения)
     */
    public int getEffectivePercent() {
        if (!showPhotos || desiredPx == 0) return 0;
        return (int) Math.round(100.0 * sidePx / desiredPx);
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
                '}';
    }
}
