package morningentree.morphe.patches.automate.premium

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags

// AutomateService.f(<flow context>, BeginningStatement, Object, Z)Z - flow execution gate.
// The flow context class is obfuscated (was B0 in 1.51.1, F0 in 1.53.1), so use "L".
internal object AutomatePremiumGateFingerprint : Fingerprint(
    returnType = "Z",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf(
        "L",
        "Lcom/llamalab/automate/BeginningStatement;",
        "Ljava/lang/Object;",
        "Z",
    ),
    filters = listOf(
        string("runningStatementCount"),
        string("checkPremiumAllow"),
    ),
)

// AutomateService.onQueryPremiumCompleted - premium state setter.
// State field was Y1 in 1.51.1 and Z1 in 1.53.x.
internal object AutomatePremiumQueryFingerprint : Fingerprint(
    definingClass = "Lcom/llamalab/automate/AutomateService;",
    name = "onQueryPremiumCompleted",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf("Lcom/android/billingclient/api/Purchase;", "Ljava/lang/Throwable;"),
    filters = listOf(
        string("onQueryPremiumCompleted failed"),
    ),
)

// MainFragment.onQueryPremiumCompleted - settings UI premium label.
// "MainSettingsFragment" log tag distinguishes this from AutomateService's copy.
internal object AutomateMainFragmentPremiumFingerprint : Fingerprint(
    definingClass = "Lcom/llamalab/automate/prefs/MainFragment;",
    name = "onQueryPremiumCompleted",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf("Lcom/android/billingclient/api/Purchase;", "Ljava/lang/Throwable;"),
    filters = listOf(
        string("MainSettingsFragment"),
    ),
)
