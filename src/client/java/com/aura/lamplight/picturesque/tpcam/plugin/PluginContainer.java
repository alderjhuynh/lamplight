package com.aura.lamplight.picturesque.tpcam.plugin;

import com.aura.lamplight.picturesque.tpcam.api.plugin.ITpcamPlugin;

public record PluginContainer(String modName, String modId, ITpcamPlugin instance, String entrypoint) {
}
