package com.deeme.behaviours.sharedinfo;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;

import javax.swing.JComponent;

import com.deeme.types.VerifierChecker;
import com.deeme.types.backpage.Utils;
import com.deemeplus.behaviors.sharedinfo.SharedInfoBehaviour;
import com.deemeplus.behaviors.sharedinfo.SharedInfoConfig;
import com.deemeplus.behaviors.sharedinfo.SharedInfoWindow;

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.extensions.ExtraMenus;
import eu.darkbot.api.extensions.Feature;
import eu.darkbot.api.extensions.FeatureInfo;
import eu.darkbot.api.extensions.PluginInfo;
import eu.darkbot.api.managers.AuthAPI;
import eu.darkbot.api.managers.ExtensionsAPI;
import eu.darkbot.api.managers.I18nAPI;

/**
 * Public entry point of the shared information feature. All the work lives in
 * the private plugin ({@link SharedInfoBehaviour}, fake entities, bus, window);
 * this class only checks the jar signature and the donor role and adds the menu
 * entry that opens the window.
 */
@Feature(name = "Shared Info [PLUS]", description = "Shares the boxes and NPCs seen by each bot with the other bot instances running on the same computer")
public class SharedInfo extends SharedInfoBehaviour implements ExtraMenus {
    private final I18nAPI i18n;
    private final FeatureInfo<?> featureInfo;

    public SharedInfo(PluginAPI api) throws SecurityException {
        super(api);

        if (!Arrays.equals(VerifierChecker.class.getSigners(), getClass().getSigners())) {
            throw new SecurityException();
        }

        AuthAPI auth = api.requireAPI(AuthAPI.class);

        VerifierChecker.requireAuthenticity(auth);

        ExtensionsAPI extensionsAPI = api.requireAPI(ExtensionsAPI.class);
        this.featureInfo = extensionsAPI.getFeatureInfo(this.getClass());
        Utils.discordDonorCheck(this.featureInfo, auth.getAuthId());

        this.i18n = api.requireAPI(I18nAPI.class);
    }

    @Override
    public boolean autoSubmenu() {
        return false;
    }

    @Override
    public Collection<JComponent> getExtraMenuItems(PluginAPI api) {
        PluginInfo pluginInfo = this.featureInfo == null ? null : this.featureInfo.getPluginInfo();
        return Collections.singletonList(SharedInfoWindow.menuItem(this, this.i18n, pluginInfo));
    }
}
