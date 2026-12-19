/*
 * SPDX-FileCopyrightText: 2026 Project Matrixx
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.applications;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import com.android.settings.core.BasePreferenceController;

/** Exposes app backup on products that include the system backup app. */
public class LocalAppBackupPreferenceController extends BasePreferenceController {

    public LocalAppBackupPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        final Intent intent = new Intent("android.settings.APP_DATA_BACKUP_SETTINGS")
                .setPackage("com.android.appdatabackup");
        final int flags = PackageManager.MATCH_DEFAULT_ONLY | PackageManager.MATCH_SYSTEM_ONLY;
        return mContext.getPackageManager().resolveActivity(intent, flags) != null
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }
}
