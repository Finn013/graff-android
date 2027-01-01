package ir.finni.graff;

/**
 * "Accounts and security" section of the Graff settings (items 57-63, ids 400-429).
 */
final class GraffSecurity {

    private GraffSecurity() {
    }

    static void register() {
        GraffToolsSection.button(GraffToolsSection.SECTION_ACCOUNTS, 400, GraffStrings.LOCK_PIN, GraffLock::change, GraffLock::pinState, null);
        GraffToolsSection.toggle(GraffToolsSection.SECTION_ACCOUNTS, 401, GraffStrings.LOCK_BIOMETRIC, GraffLock.KEY_BIOMETRIC, true, GraffStrings.LOCK_INFO, null);
        GraffToolsSection.button(GraffToolsSection.SECTION_ACCOUNTS, 402, GraffStrings.HIDDEN_ACCOUNTS, GraffHiddenAccounts::open, () -> String.valueOf(GraffHiddenAccounts.count()), GraffStrings.HIDDEN_ACCOUNTS_INFO);
    }
}
