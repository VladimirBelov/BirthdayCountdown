/*
 * *
 *  * Created by Vladimir Belov on 03.12.2026, 01:42
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 03.12.2026, 01:25
 *
 */

package org.vovka.birthdaycountdown.utils;

import android.content.Context;
import android.os.Build;
import android.util.DisplayMetrics;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

/**
 * Утилиты для расчёта параметров фото виджетов.
 */
public class WidgetPhotoBudget {
    private static final String TAG = "WidgetPhotoBudget";

    /** Минимальный порог размера фото, ниже которого фото отключаются */
    private static final int MIN_PHOTO_SIDE_PX = 24;

    /** Максимальный размер фото (пиксели) */
    public static final int MAX_PHOTO_SIDE_PX = 300;

    /**
     * Рассчитывает параметры фото для виджета.
     *
     * @param context         Контекст для доступа к ресурсам
     * @param widgetPref      Настройки виджета (список строк)
     * @param widgetWidth     Ширина виджета (dp), 0 если неизвестна
     * @param eventCount      Количество событий для отображения
     * @param showPhotos      Показывать ли фото (из настроек инфо)
     * @param widgetType      Тип виджета (для логирования)
     * @param appWidgetId     ID виджета (для логирования)
     * @param debugOn         Включено ли логирование
     * @return Результат расчёта параметров
     */
    @NonNull
    public static PhotoParams calcPhotoParams(@NonNull Context context, @NonNull List<String> widgetPref,
                                              int widgetWidth,  int eventCount,  boolean showPhotos,
                                              @Nullable String widgetType, int appWidgetId,
                                              boolean debugOn) {

        return calcPhotoParams(context, widgetPref, widgetWidth, eventCount, showPhotos,
                widgetType, appWidgetId, debugOn, 0);
    }

    @NonNull
    public static PhotoParams calcPhotoParams(@NonNull Context context, @NonNull List<String> widgetPref,
                                              int widgetWidth, int eventCount, boolean showPhotos,
                                              @Nullable String widgetType, int appWidgetId,
                                              boolean debugOn, long reservedBytes) {
        int roundingFactor = ImageUtils.getRoundingFactor(widgetPref);
        if (!showPhotos || eventCount == 0) {
            return new PhotoParams(0, roundingFactor, false, 0, 0, 0, eventCount, false);
        }

        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        final int sw = Math.min(dm.widthPixels, dm.heightPixels);
        final int sh = Math.max(dm.widthPixels, dm.heightPixels);
        long budgetBytes = Math.max(0, Math.max(1024L * 1024, Math.min(10L * 1024 * 1024, (6L * sw * sh) / 2)) - reservedBytes);

        // Читаем коэффициент фото напрямую из настройки (позиция 1, элемент 2)
        double resizeFactor = 1.0;
        boolean isAuto = false;
        if (widgetPref.size() > 1) {
            String[] prefArrayMagnify = widgetPref.get(1).split("\\+", -1);
            if (prefArrayMagnify.length >= 2) {
                String prefMagnify = prefArrayMagnify[1];
                if (prefMagnify.contains(".")) {
                    try {
                        double value = Double.parseDouble(prefMagnify);
                        if (value == 0.0) {
                            isAuto = true;  // "Авто" — масштабируется с виджетом
                        } else if (value > 0) {
                            resizeFactor = value;
                        }
                    } catch (NumberFormatException ignored) { /**/ }
                }
            }
        }

        // Базовый размер фото
        float density = dm.density;
        final int base;
        if (isAuto) {
            // "Авто" — масштабируется с шириной виджета
            base = widgetWidth > 0
                    ? (int) (widgetWidth * density * 1.2 / 6)
                    : (int) (dm.widthPixels * 1.2 / 7);
        } else {
            // Фиксированные проценты — не зависят от ширины виджета
            base = (int) (dm.widthPixels * 1.2 / 7);
        }

        resizeFactor = Math.max(0.5, Math.min(resizeFactor, 2.0));
        final int desiredPx = (int) Math.round(base * resizeFactor);
        final int planned = Math.max(1, eventCount);

        final boolean budgetApplies = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM;
        final int maxByBudgetPx = budgetApplies
                ? (int) Math.floor(Math.sqrt((double) (budgetBytes / planned) / 4))
                : Integer.MAX_VALUE;

        int sidePx = Math.min(Math.min(desiredPx, maxByBudgetPx), MAX_PHOTO_SIDE_PX);
        if (sidePx < MIN_PHOTO_SIDE_PX) sidePx = 0;

        if (debugOn) {
            Log.i(TAG, "photo: widget=" + (widgetType != null ? widgetType : "?") + "#" + appWidgetId
                    + " desired=" + desiredPx + " side=" + sidePx
                    + " items=" + eventCount + " budget=" + budgetBytes
                    + " reserved=" + reservedBytes + " width=" + widgetWidth
                    + (budgetApplies ? "" : " [no budget]")
                    + (isAuto ? " [auto]" : ""));
        }

        return new PhotoParams(sidePx, roundingFactor, true, budgetBytes, desiredPx, maxByBudgetPx, eventCount, isAuto);
    }

    /**
     * Размер «фото ближайшего события» (hero) в WidgetList:
     * та же база, что у строк, но без деления на число элементов.
     */
    public static int calcHeroSidePx(@NonNull Context context, int widgetWidth, double resizeFactor) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        final int base = widgetWidth > 0
                ? (int) (widgetWidth * dm.density * 1.2 / 6)
                : (int) (dm.widthPixels * 1.2 / 7);
        double f = resizeFactor <= 0 ? 1 : Math.max(0.5, Math.min(resizeFactor, 2.0));
        return Math.min((int) Math.round(base * f), MAX_PHOTO_SIDE_PX);
    }

    /** Байты, которые займёт квадратное hero-фото указанного размера */
    public static long heroBytes(int heroSidePx) {
        return 4L * heroSidePx * heroSidePx;
    }

    /**
     * Рассчитывает базовый размер фото (без учёта бюджета) для заданной ширины виджета.
     * Используется для отображения подсказок в UI.
     */
    public static int calcBaseSidePx(@NonNull Context context, int widgetWidth) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        float density = dm.density;
        return widgetWidth > 0
                ? (int) (widgetWidth * density * 1.2 / 6)
                : (int) (dm.widthPixels * 1.2 / 7);
    }

}
