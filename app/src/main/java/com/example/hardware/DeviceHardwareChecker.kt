package com.example.hardware

import android.app.ActivityManager
import android.content.Context
import android.hardware.input.InputManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.InputDevice
import com.example.model.ControllerSupport
import com.example.model.GameSpecs
import kotlin.math.roundToInt

data class ConnectedController(
  val id: Int,
  val name: String,
  val isExternal: Boolean,
)

data class DeviceHardwareProfile(
  val deviceModel: String,
  val totalRamGb: Double,
  val availableStorageMb: Long,
  val androidSdkInt: Int,
  val androidVersionLabel: String,
  val primaryAbi: String,
  val connectedControllers: List<ConnectedController>,
) {
  val formattedRam: String
    get() = String.format(java.util.Locale.US, "%.1f GB", totalRamGb)

  val formattedAvailableStorage: String
    get() =
      if (availableStorageMb >= 1024L) {
        String.format(java.util.Locale.US, "%.1f GB", availableStorageMb / 1024.0)
      } else {
        "$availableStorageMb MB"
      }
}

enum class CheckStatus {
  PASS,
  WARN,
  FAIL,
}

data class SpecCheckLine(
  val label: String,
  val required: String,
  val deviceValue: String,
  val status: CheckStatus,
)

data class CompatibilityResult(
  val overallStatus: CheckStatus,
  val summary: String,
  val lines: List<SpecCheckLine>,
)

object DeviceHardwareChecker {

  fun inspectDevice(context: Context): DeviceHardwareProfile {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    activityManager?.getMemoryInfo(memInfo)
    val totalRamGb =
      if (memInfo.totalMem > 0L) {
        (memInfo.totalMem / (1024.0 * 1024.0 * 1024.0))
      } else {
        4.0
      }

    val availableStorageMb =
      try {
        val stat = StatFs(Environment.getDataDirectory().path)
        (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)
      } catch (_: Exception) {
        8192L
      }

    val manufacturer =
      Build.MANUFACTURER.replaceFirstChar {
        if (it.isLowerCase()) it.titlecase(java.util.Locale.US) else it.toString()
      }
    val model =
      if (Build.MODEL.startsWith(manufacturer, ignoreCase = true)) {
        Build.MODEL
      } else {
        "$manufacturer ${Build.MODEL}"
      }

    val controllers = detectConnectedControllers(context)

    return DeviceHardwareProfile(
      deviceModel = model,
      totalRamGb = totalRamGb,
      availableStorageMb = availableStorageMb,
      androidSdkInt = Build.VERSION.SDK_INT,
      androidVersionLabel = "Android ${Build.VERSION.RELEASE}",
      primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
      connectedControllers = controllers,
    )
  }

  fun detectConnectedControllers(context: Context): List<ConnectedController> {
    val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
    val deviceIds = inputManager?.inputDeviceIds ?: InputDevice.getDeviceIds()
    val result = mutableListOf<ConnectedController>()

    for (deviceId in deviceIds) {
      val dev = inputManager?.getInputDevice(deviceId) ?: InputDevice.getDevice(deviceId) ?: continue
      val sources = dev.sources
      val isGamepad =
        (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
          (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
      if (isGamepad && !dev.isVirtual) {
        result.add(
          ConnectedController(
            id = dev.id,
            name = dev.name.ifBlank { "Bluetooth Gamepad" },
            isExternal =
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) dev.isExternal else true,
          )
        )
      }
    }
    return result
  }

  fun evaluateCompatibility(
    specs: GameSpecs,
    controllerSupport: ControllerSupport,
    profile: DeviceHardwareProfile,
  ): CompatibilityResult {
    val roundedRam = profile.totalRamGb.roundToInt().coerceAtLeast(1)
    val ramStatus =
      when {
        profile.totalRamGb + 0.35 >= specs.recRamGb -> CheckStatus.PASS
        profile.totalRamGb + 0.35 >= specs.minRamGb -> CheckStatus.WARN
        else -> CheckStatus.FAIL
      }

    val storageStatus =
      when {
        profile.availableStorageMb >= specs.storageMb * 1.25 -> CheckStatus.PASS
        profile.availableStorageMb >= specs.storageMb -> CheckStatus.WARN
        else -> CheckStatus.FAIL
      }

    val osStatus =
      if (profile.androidSdkInt >= specs.minAndroidSdk) CheckStatus.PASS else CheckStatus.FAIL

    val controllerStatus =
      when {
        controllerSupport == ControllerSupport.TOUCH_ONLY -> CheckStatus.PASS
        profile.connectedControllers.isNotEmpty() -> CheckStatus.PASS
        else -> CheckStatus.WARN
      }

    val lines =
      listOf(
        SpecCheckLine(
          label = "Memory (RAM)",
          required = "${specs.minRamGb} GB min (${specs.recRamGb} GB rec)",
          deviceValue = "${profile.formattedRam} (${roundedRam} GB tier)",
          status = ramStatus,
        ),
        SpecCheckLine(
          label = "Local Storage",
          required = "${specs.formattedStorage} free",
          deviceValue = "${profile.formattedAvailableStorage} free",
          status = storageStatus,
        ),
        SpecCheckLine(
          label = "OS Level",
          required = "${specs.minAndroidLabel} (API ${specs.minAndroidSdk})",
          deviceValue = "${profile.androidVersionLabel} (API ${profile.androidSdkInt})",
          status = osStatus,
        ),
        SpecCheckLine(
          label = "Controller",
          required = controllerSupport.label,
          deviceValue =
            if (profile.connectedControllers.isNotEmpty()) {
              profile.connectedControllers.joinToString { it.name }
            } else {
              "No BT pad paired right now"
            },
          status = controllerStatus,
        ),
      )

    val hasFail = lines.any { it.status == CheckStatus.FAIL }
    val hasWarn = lines.any { it.status == CheckStatus.WARN }
    val overall =
      when {
        hasFail -> CheckStatus.FAIL
        hasWarn -> CheckStatus.WARN
        else -> CheckStatus.PASS
      }

    val summary =
      when {
        hasFail -> "Below minimum specs on this device"
        controllerStatus == CheckStatus.WARN &&
          controllerSupport == ControllerSupport.FULL_BLUETOOTH ->
          "Hardware meets specs — pair a Bluetooth controller to play"
        hasWarn -> "Meets minimum specs (close to threshold)"
        else -> "Ready to run locally at ${specs.targetFps}"
      }

    return CompatibilityResult(overallStatus = overall, summary = summary, lines = lines)
  }
}
