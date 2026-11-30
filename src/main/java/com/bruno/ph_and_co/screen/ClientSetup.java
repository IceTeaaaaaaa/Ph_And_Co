package com.bruno.ph_and_co.screen;

import com.bruno.ph_and_co.menu.ModMenus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

public class ClientSetup {

    public static void onRegisterMenus(RegisterMenuScreensEvent event) {
        event.register(ModMenus.MORTAR_MENU.get(), MortarScreen::new);
        event.register(ModMenus.PRESSURE_CHAMBER_MENU.get(), PressureChamberScreen::new);
    }
}
