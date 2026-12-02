package com.ca.periodtracker

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class PrivacyConfigurationTest {
    private val androidNamespace = "http://schemas.android.com/apk/res/android"

    @Test fun `merged release manifest forbids networking and backup`() {
        val document = parse(File(requireNotNull(System.getProperty("periodtracker.releaseManifest"))))
        val permissions = document.getElementsByTagName("uses-permission")
        val forbidden = setOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE", "android.permission.ACCESS_WIFI_STATE", "android.permission.GET_ACCOUNTS", "com.google.android.gms.permission.AD_ID")
        for (index in 0 until permissions.length) {
            val name = (permissions.item(index) as Element).getAttributeNS(androidNamespace, "name")
            assertFalse("Forbidden production permission: $name", name in forbidden)
        }
        val application = document.getElementsByTagName("application").item(0) as Element
        assertEquals("false", application.getAttributeNS(androidNamespace, "allowBackup"))
        assertEquals("false", application.getAttributeNS(androidNamespace, "fullBackupContent"))
        assertEquals("@xml/data_extraction_rules", application.getAttributeNS(androidNamespace, "dataExtractionRules"))
    }

    @Test fun `cloud backup and device transfer exclude every private storage domain`() {
        val document = parse(File("src/main/res/xml/data_extraction_rules.xml"))
        val expected = setOf("root", "file", "database", "sharedpref", "external", "device_root", "device_file", "device_database", "device_sharedpref")
        listOf("cloud-backup", "device-transfer").forEach { type ->
            val section = document.getElementsByTagName(type).item(0) as Element
            assertEquals(0, section.getElementsByTagName("include").length)
            val excludes = section.getElementsByTagName("exclude")
            val actual = (0 until excludes.length).map {
                val exclude = excludes.item(it) as Element
                assertEquals(".", exclude.getAttribute("path"))
                exclude.getAttribute("domain")
            }.toSet()
            assertEquals(expected, actual)
        }
    }

    private fun parse(file: File) = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    }.newDocumentBuilder().parse(file)
}
