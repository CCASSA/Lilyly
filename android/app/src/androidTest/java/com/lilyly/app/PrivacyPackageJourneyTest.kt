package com.lilyly.app

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser

@RunWith(AndroidJUnit4::class)
class PrivacyPackageJourneyTest {
    @Test fun installedAppOptsOutOfAndroidBackupAndIncludesFullStorageExclusions() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(0,context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
        @Suppress("DEPRECATION")
        val permissions=context.packageManager.getPackageInfo(context.packageName,PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toSet()
        assertFalse("android.permission.INTERNET" in permissions)
        val domains=setOf("root","file","database","sharedpref","external","device_root","device_file","device_database","device_sharedpref")
        fun readGroups(resource:Int):Map<String,Set<String>> {
            val groups=linkedMapOf<String,MutableSet<String>>()
            var group=""
            context.resources.getXml(resource).use { xml ->
                while(xml.next()!=XmlPullParser.END_DOCUMENT) if(xml.eventType==XmlPullParser.START_TAG) {
                    when(xml.name) {
                        "full-backup-content","cloud-backup","device-transfer" -> {group=xml.name;groups[group]=linkedSetOf()}
                        "exclude" -> {
                            assertEquals(".",xml.getAttributeValue(null,"path"))
                            groups.getValue(group).add(checkNotNull(xml.getAttributeValue(null,"domain")))
                        }
                        "include" -> fail("Android-managed backup must not include any Lilyly files")
                    }
                }
            }
            return groups
        }
        assertEquals(mapOf("full-backup-content" to domains),readGroups(R.xml.lilyly_legacy_backup_rules))
        assertEquals(mapOf("cloud-backup" to domains,"device-transfer" to domains),readGroups(R.xml.lilyly_data_extraction_rules))
    }
}
