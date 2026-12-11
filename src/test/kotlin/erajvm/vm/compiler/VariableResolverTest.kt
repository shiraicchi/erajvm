package erajvm.vm.compiler

import erajvm.vm.ArrayVariable
import erajvm.vm.VariableCode
import erajvm.vm.VariableStore
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Timeout

@Timeout(value = 10, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class VariableResolverTest {
    // 10 seconds: pure data checks, no instruction execution.

    private val resolver = VariableResolver()
    private val context = ResolveContext(VariableStore())

    @Test
    fun `built-in integer variables resolve to their codes`() {
        assertEquals(VariableCode.DAY, resolver.resolve("DAY", context).code)
        assertEquals(VariableCode.MONEY, resolver.resolve("MONEY", context).code)
        assertEquals(VariableCode.FLAG, resolver.resolve("FLAG", context).code)
        assertEquals(VariableCode.TFLAG, resolver.resolve("TFLAG", context).code)
        assertEquals(VariableCode.LOCAL, resolver.resolve("LOCAL", context).code)
        assertEquals(VariableCode.ARG, resolver.resolve("ARG", context).code)
        assertEquals(VariableCode.GLOBAL, resolver.resolve("GLOBAL", context).code)
        assertEquals(VariableCode.RANDDATA, resolver.resolve("RANDDATA", context).code)
        assertEquals(VariableCode.A, resolver.resolve("A", context).code)
        assertEquals(VariableCode.Z, resolver.resolve("Z", context).code)
    }

    @Test
    fun `integer variable names are case-insensitive`() {
        assertEquals(VariableCode.MONEY, resolver.resolve("money", context).code)
        assertEquals(VariableCode.MONEY, resolver.resolve("Money", context).code)
        assertEquals(VariableCode.FLAG, resolver.resolve("flag", context).code)
        assertEquals(VariableCode.A, resolver.resolve("a", context).code)
    }

    @Test
    fun `built-in string variables resolve to their codes`() {
        assertEquals(VariableCode.SAVESTR, resolver.resolve("SAVESTR", context).code)
        assertEquals(VariableCode.STR, resolver.resolve("STR", context).code)
        assertEquals(VariableCode.RESULTS, resolver.resolve("RESULTS", context).code)
        assertEquals(VariableCode.TSTR, resolver.resolve("TSTR", context).code)
        assertEquals(VariableCode.LOCALS, resolver.resolve("LOCALS", context).code)
        assertEquals(VariableCode.ARGS, resolver.resolve("ARGS", context).code)
        assertEquals(VariableCode.GLOBALS, resolver.resolve("GLOBALS", context).code)
    }

    @Test
    fun `string variable names are case-insensitive`() {
        assertEquals(VariableCode.STR, resolver.resolve("str", context).code)
        assertEquals(VariableCode.TSTR, resolver.resolve("tStr", context).code)
    }

    @Test
    fun `character data integer variables resolve to their codes`() {
        assertEquals(VariableCode.ISASSI, resolver.resolve("ISASSI", context).code)
        assertEquals(VariableCode.NO, resolver.resolve("NO", context).code)
        assertEquals(VariableCode.BASE, resolver.resolve("BASE", context).code)
        assertEquals(VariableCode.MAXBASE, resolver.resolve("MAXBASE", context).code)
        assertEquals(VariableCode.ABL, resolver.resolve("ABL", context).code)
        assertEquals(VariableCode.TALENT, resolver.resolve("TALENT", context).code)
        assertEquals(VariableCode.EXP, resolver.resolve("EXP", context).code)
        assertEquals(VariableCode.MARK, resolver.resolve("MARK", context).code)
        assertEquals(VariableCode.PALAM, resolver.resolve("PALAM", context).code)
        assertEquals(VariableCode.SOURCE, resolver.resolve("SOURCE", context).code)
        assertEquals(VariableCode.EX, resolver.resolve("EX", context).code)
        assertEquals(VariableCode.CFLAG, resolver.resolve("CFLAG", context).code)
        assertEquals(VariableCode.JUEL, resolver.resolve("JUEL", context).code)
        assertEquals(VariableCode.RELATION, resolver.resolve("RELATION", context).code)
        assertEquals(VariableCode.EQUIP, resolver.resolve("EQUIP", context).code)
        assertEquals(VariableCode.TEQUIP, resolver.resolve("TEQUIP", context).code)
        assertEquals(VariableCode.STAIN, resolver.resolve("STAIN", context).code)
        assertEquals(VariableCode.GOTJUEL, resolver.resolve("GOTJUEL", context).code)
        assertEquals(VariableCode.NOWEX, resolver.resolve("NOWEX", context).code)
        assertEquals(VariableCode.DOWNBASE, resolver.resolve("DOWNBASE", context).code)
        assertEquals(VariableCode.CUP, resolver.resolve("CUP", context).code)
        assertEquals(VariableCode.CDOWN, resolver.resolve("CDOWN", context).code)
        assertEquals(VariableCode.TCVAR, resolver.resolve("TCVAR", context).code)
    }

    @Test
    fun `character data variables carry the character index from context`() {
        val charaContext = ResolveContext(VariableStore(), charaIndex = 7)
        assertEquals(7, resolver.resolve("ABL", charaContext).charaIndex)
        assertEquals(7, resolver.resolve("BASE", charaContext).charaIndex)
        assertEquals(7, resolver.resolve("NO", charaContext).charaIndex)
        assertEquals(7, resolver.resolve("ISASSI", charaContext).charaIndex)
        // null charaIndex means TARGET is implicit — still resolves.
        assertEquals(null, resolver.resolve("ABL", context).charaIndex)
    }

    @Test
    fun `character data names are case-insensitive`() {
        assertEquals(VariableCode.ABL, resolver.resolve("abl", context).code)
        assertEquals(VariableCode.BASE, resolver.resolve("Base", context).code)
        assertEquals(VariableCode.EXP, resolver.resolve("EXP", context).code)
        assertEquals(VariableCode.TCVAR, resolver.resolve("tcvar", context).code)
    }

    @Test
    fun `character data string variables resolve to their codes`() {
        assertEquals(VariableCode.NAME, resolver.resolve("NAME", context).code)
        assertEquals(VariableCode.CALLNAME, resolver.resolve("CALLNAME", context).code)
        assertEquals(VariableCode.NICKNAME, resolver.resolve("NICKNAME", context).code)
        assertEquals(VariableCode.MASTERNAME, resolver.resolve("MASTERNAME", context).code)
        assertEquals(VariableCode.CSTR, resolver.resolve("CSTR", context).code)
    }

    @Test
    fun `character data string variables carry charaIndex`() {
        val charaContext = ResolveContext(VariableStore(), charaIndex = 3)
        assertEquals(3, resolver.resolve("NAME", charaContext).charaIndex)
        assertEquals(3, resolver.resolve("CSTR", charaContext).charaIndex)
    }

    @Test
    fun `2D arrays resolve to their codes`() {
        assertEquals(VariableCode.CDFLAG, resolver.resolve("CDFLAG", context).code)
        assertEquals(VariableCode.DITEMTYPE, resolver.resolve("DITEMTYPE", context).code)
        assertEquals(VariableCode.DA, resolver.resolve("DA", context).code)
        assertEquals(VariableCode.DB, resolver.resolve("DB", context).code)
        assertEquals(VariableCode.DC, resolver.resolve("DC", context).code)
        assertEquals(VariableCode.DD, resolver.resolve("DD", context).code)
        assertEquals(VariableCode.DE, resolver.resolve("DE", context).code)
    }

    @Test
    fun `3D arrays resolve to their codes`() {
        assertEquals(VariableCode.TA, resolver.resolve("TA", context).code)
        assertEquals(VariableCode.TB, resolver.resolve("TB", context).code)
    }

    @Test
    fun `2D and 3D arrays have no charaIndex`() {
        assertEquals(null, resolver.resolve("DA", context).charaIndex)
        assertEquals(null, resolver.resolve("TA", context).charaIndex)
        // CDFLAG is character data AND 2D, so it keeps charaIndex from context.
        val charaContext = ResolveContext(VariableStore(), charaIndex = 5)
        assertEquals(5, resolver.resolve("CDFLAG", charaContext).charaIndex)
    }

    @Test
    fun `calculated variables resolve to their codes`() {
        assertEquals(VariableCode.RAND, resolver.resolve("RAND", context).code)
        assertEquals(VariableCode.CHARANUM, resolver.resolve("CHARANUM", context).code)
    }

    @Test
    fun `calculated variables have no charaIndex`() {
        assertEquals(null, resolver.resolve("RAND", context).charaIndex)
        assertEquals(null, resolver.resolve("CHARANUM", context).charaIndex)
    }

    @Test
    fun `a #DIM user array resolves to VAR with its creation-order id`() {
        val store = VariableStore()
        store.declareArray(ArrayVariable("MYARR", isString = false, lengths = intArrayOf(10)))
        val ctx = ResolveContext(store)
        val resolved = resolver.resolve("MYARR", ctx)
        assertEquals(VariableCode.VAR, resolved.code)
        assertEquals(listOf(0), resolved.indices)
    }

    @Test
    fun `a #DIM string array resolves to VARS with its creation-order id`() {
        val store = VariableStore()
        store.declareArray(ArrayVariable("STRS", isString = true, lengths = intArrayOf(4)))
        val ctx = ResolveContext(store)
        val resolved = resolver.resolve("STRS", ctx)
        assertEquals(VariableCode.VARS, resolved.code)
        assertEquals(listOf(0), resolved.indices)
    }

    @Test
    fun `user arrays take creation-order ids in declaration order`() {
        val store = VariableStore()
        store.declareArray(ArrayVariable("FIRST", isString = false, lengths = intArrayOf(10)))
        store.declareArray(ArrayVariable("SECOND", isString = false, lengths = intArrayOf(5)))
        val ctx = ResolveContext(store)
        assertEquals(listOf(0), resolver.resolve("FIRST", ctx).indices)
        assertEquals(listOf(1), resolver.resolve("SECOND", ctx).indices)
    }

    @Test
    fun `user array names are case-insensitive`() {
        val store = VariableStore()
        store.declareArray(ArrayVariable("MYARR", isString = false, lengths = intArrayOf(10)))
        val ctx = ResolveContext(store)
        assertEquals(listOf(0), resolver.resolve("myarr", ctx).indices)
        assertEquals(listOf(0), resolver.resolve("MyArr", ctx).indices)
    }

    // Task 2.7: `GBL_`/`LOCAL_`/`ARG_` are not language prefixes — they are ordinary
    // user-chosen `#DIM` names (anon-tw writes `#DIM LOCAL_地主`), so they must resolve
    // through the generic name path and never be shadowed by the built-in ARG/LOCAL maps.
    @Test
    fun `#DIM names starting with GBL_, LOCAL_ or ARG_ are not prefixes`() {
        val store = VariableStore()
        store.declareArray(ArrayVariable("LOCAL_地主", isString = false, lengths = intArrayOf(10)))
        store.declareArray(ArrayVariable("GBL_STATE", isString = false, lengths = intArrayOf(4)))
        store.declareArray(ArrayVariable("ARG_SPR", isString = true, lengths = intArrayOf(8)))
        val ctx = ResolveContext(store)
        assertEquals(listOf(0), resolver.resolve("LOCAL_地主", ctx).indices)
        assertEquals(listOf(1), resolver.resolve("GBL_STATE", ctx).indices)
        val argSpr = resolver.resolve("ARG_SPR", ctx)
        assertEquals(VariableCode.VARS, argSpr.code)
        assertEquals(listOf(2), argSpr.indices)
    }

    @Test
    fun `prefixed names are case-insensitive and never collide with built-ins`() {
        val store = VariableStore()
        store.declareArray(ArrayVariable("LOCAL_foo", isString = false, lengths = intArrayOf(3)))
        val ctx = ResolveContext(store)
        assertEquals(listOf(0), resolver.resolve("local_FOO", ctx).indices)
        // The bare built-ins still resolve to their own codes.
        assertEquals(VariableCode.LOCAL, resolver.resolve("LOCAL", context).code)
        assertEquals(VariableCode.ARG, resolver.resolve("ARG", context).code)
        assertEquals(VariableCode.GLOBAL, resolver.resolve("GLOBAL", context).code)
    }

    @Test
    fun `csv function names are recognized as functions not variables`() {
        val e1 = assertFailsWith<CompileException> { resolver.resolve("CHARDATA", context) }
        assertEquals("CHARDATA is a built-in function, not a variable", e1.message)
        val e2 = assertFailsWith<CompileException> { resolver.resolve("ITEMDATA", context) }
        assertEquals("ITEMDATA is a built-in function, not a variable", e2.message)
        val e3 = assertFailsWith<CompileException> { resolver.resolve("SKILLDATA", context) }
        assertEquals("SKILLDATA is a built-in function, not a variable", e3.message)
    }

    @Test
    fun `csv function names are case-insensitive`() {
        val e = assertFailsWith<CompileException> { resolver.resolve("chardata", context) }
        assert(e.message!!.contains("is a built-in function")) { "got: ${e.message}" }
    }

    @Test
    fun `unknown variable throws CompileException`() {
        val e = assertFailsWith<CompileException> { resolver.resolve("NOTAVAR", context) }
        assertEquals("unknown variable: NOTAVAR", e.message)
    }
}
