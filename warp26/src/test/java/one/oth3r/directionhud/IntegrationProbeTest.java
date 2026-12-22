package com.artillexstudios.axintegrations;

import com.artillexstudios.axintegrations.functions.EnableFunction;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.*;
import org.mockito.MockedStatic;
import java.lang.reflect.Method;
import java.util.Map;
import static org.mockito.Mockito.*;

class IntegrationProbeTest {
    private MockedStatic<Bukkit> bukkit;
    private PluginManager manager;
    private Method load;

    @BeforeEach void prepare() throws Exception {
        bukkit = mockStatic(Bukkit.class);
        manager = mock(PluginManager.class);
        bukkit.when(Bukkit::getPluginManager).thenReturn(manager);
        when(manager.getPlugins()).thenReturn(new Plugin[0]);
        load = IntegrationManager.class.getDeclaredMethod("loadIntegration", Integration.class, EnableFunction.class);
        load.setAccessible(true);
    }
    @AfterEach void cleanup() throws Exception {
        var field=IntegrationManager.class.getDeclaredField("registeredIntegrations");
        field.setAccessible(true);((Map<?,?>)field.get(null)).clear();bukkit.close();
    }
    private Integration integration(String name, IntegrationType type, boolean builtin) {
        var i=mock(Integration.class);
        when(i.getName()).thenReturn(name);when(i.getType()).thenReturn(type);
        when(i.isBuiltin()).thenReturn(builtin);when(i.canLoad()).thenReturn(true);
        when(i.setup()).thenReturn(true);return i;
    }
    private void installed(String name, boolean enabled) {
        Plugin p=mock(Plugin.class);when(p.getName()).thenReturn(name);when(p.isEnabled()).thenReturn(enabled);
        when(manager.getPlugins()).thenReturn(new Plugin[]{p});
    }
    private void probe(Integration i, boolean enabled) throws Exception {load.invoke(null,i,(EnableFunction)n->enabled);}

    @Test void disabledConfigNeverRunsCanLoadEvenForInstalledProvider() throws Exception {
        installed("GriefPrevention",true);var i=integration("GriefPrevention",IntegrationType.PROTECTION,true);
        probe(i,false);verify(i,never()).canLoad();verify(i,never()).setup();
    }
    @Test void missingGriefPreventionNeverSearchesGlobalClasspath() throws Exception {
        var i=integration("GriefPrevention",IntegrationType.PROTECTION,true);
        probe(i,true);verify(i,never()).canLoad();verify(i,never()).setup();
    }
    @Test void worldGuardRemainsEnabledAndMatchingIsCaseInsensitive() throws Exception {
        installed("worldguard",true);var i=integration("WorldGuard",IntegrationType.PROTECTION,true);
        probe(i,true);verify(i).canLoad();verify(i).setup();
        Assertions.assertTrue(IntegrationManager.getIntegrations(IntegrationType.PROTECTION.getClazz()).contains(i));
    }
    @Test void disabledProviderIsNotProbed() throws Exception {
        installed("WorldGuard",false);var i=integration("WorldGuard",IntegrationType.PROTECTION,true);
        probe(i,true);verify(i,never()).canLoad();
    }
    @Test void builtinExperienceAndLevelNeedNoPlugin() throws Exception {
        for(String name:new String[]{"Experience","Level"}) {
            var i=integration(name,IntegrationType.CURRENCY,true);probe(i,true);verify(i).canLoad();verify(i).setup();
        }
    }
    @Test void vanillaNamesDoNotBypassProtectionProviderCheck() throws Exception {
        var i=integration("Experience",IntegrationType.PROTECTION,true);probe(i,true);verify(i,never()).canLoad();
    }
    @Test void excellentClaimsHistoricalNameIsPreserved() throws Exception {
        installed("ExcellentClaims",true);var i=integration("ExcellentEconomy",IntegrationType.PROTECTION,true);
        probe(i,true);verify(i).canLoad();verify(i).setup();
    }
    @Test void economyStillUsesItsOwnProvider() throws Exception {
        installed("ExcellentEconomy",true);var i=integration("ExcellentEconomy",IntegrationType.CURRENCY,true);
        probe(i,true);verify(i).canLoad();verify(i).setup();
    }
    @Test void playerPointsAndVaultRemainNativeIntegrations() throws Exception {
        for(String name:new String[]{"PlayerPoints","Vault"}) {
            installed(name,true);var i=integration(name,IntegrationType.CURRENCY,true);probe(i,true);verify(i).canLoad();verify(i).setup();
        }
    }
    @Test void externalIntegrationOwnsItsLoadContract() throws Exception {
        var i=integration("CustomExternalName",IntegrationType.PROTECTION,false);probe(i,true);verify(i).canLoad();verify(i).setup();
    }
    @Test void rejectedCanLoadDoesNotRegisterOrSetup() throws Exception {
        installed("WorldGuard",true);var i=integration("WorldGuard",IntegrationType.PROTECTION,true);
        when(i.canLoad()).thenReturn(false);probe(i,true);verify(i,never()).setup();
        Assertions.assertFalse(IntegrationManager.getIntegrations(IntegrationType.PROTECTION.getClazz()).contains(i));
    }
}
