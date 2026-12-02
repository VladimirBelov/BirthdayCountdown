/*
 * *
 *  * Created by Vladimir Belov on 02.12.2026, 15:42
 *  * Copyright (c) 2018 - 2026. All rights reserved.
 *  * Last modified 02.12.2026, 15:06
 *
 */

package org.vovka.birthdaycountdown;

import android.content.Intent;
import android.widget.RemoteViewsService;

/**
 * Этот класс предоставляет сервис для заполнения виджета "Списковый виджет с фото" данными.
 * Он действует как мост между виджетом и источником данных. Он использует
 * реализацию {@link android.widget.RemoteViewsService.RemoteViewsFactory} для управления списком представлений,
 * которые отображаются в виджете.
 * @deprecated Используется только на API < 31.
 * На API 31+ коллекция собирается напрямую через RemoteCollectionItems.
 */
@SuppressWarnings("DeprecatedIsStillUsed")
@Deprecated
public class WidgetPhotoListService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new WidgetPhotoListDataProvider(this.getApplicationContext(), intent);
    }

}
