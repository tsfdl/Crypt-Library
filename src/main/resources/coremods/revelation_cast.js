// RevelationFix 4.9 的加载插件在选择 Mixin 时就引用 EventUtil，常规 Mixin 可能来不及应用。
// 在 DarkWand 外层发布会早于禁咒、冰冻和参数修正。只替换中转方法内最终的法术调用。
function initializeCoreMod() {
    var api = Java.type('net.minecraftforge.coremod.api.ASMAPI');
    var op = Java.type('org.objectweb.asm.Opcodes');
    var Call = Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var bridge = 'com/tsfdl/cryptlibrary/compat/revelationfix/common/spell/casting/RevelationCastBridge';
    var spell = 'com/Polarice3/Goety/api/magic/ISpell';
    var stack = 'Lnet/minecraft/world/item/ItemStack;';
    var args = 'Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;' + stack;
    var end = 'Lcom/Polarice3/Goety/common/magic/SpellStat;)V';
    var specs = [
        ['redirectStartSpell', 'startSpell', ''],
        ['redirectUseSpell', 'useSpell', 'I'],
        ['redirectSpellResult', 'SpellResult', ''],
        ['redirectStopSpell', 'stopSpell', stack + 'I']
    ];

    function match(node, spec) {
        var tail = args + spec[2] + end;
        var desc = '(L' + spell + ';' + tail;
        var hit = null;
        for (var i = 0; i < node.methods.size(); i++) {
            var m = node.methods.get(i);
            if (String(m.name) !== spec[0] || String(m.desc) !== desc || !(m.access & op.ACC_STATIC)) continue;
            for (var insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() !== op.INVOKEINTERFACE || !insn.itf || String(insn.owner) !== spell ||
                        String(insn.name) !== spec[1] || String(insn.desc) !== '(' + tail) continue;
                if (hit !== null) return null;
                // 原接收者变为静态方法首参，操作数栈高度和原有异常处理范围保持不变。
                hit = { list: m.instructions, oldCall: insn, newCall: new Call(op.INVOKESTATIC, bridge, spec[1], desc, false) };
            }
        }
        return hit;
    }

    return { 'crypt_library_revelation_cast': {
        'target': { 'type': 'CLASS', 'name': 'com.mega.revelationfix.util.EventUtil' },
        'transformer': function(node) {
            // 先验证四个唯一接点，任何一项不符都保留整条原生路径。
            var changes = [];
            for (var i = 0; i < specs.length; i++) {
                var change = match(node, specs[i]);
                if (change === null) {
                    api.log('WARN', 'Crypt Library: unexpected ' + specs[i][0] + '; retaining all original spell calls');
                    return node;
                }
                changes.push(change);
            }
            changes.forEach(function(c) { c.list.set(c.oldCall, c.newCall); });
            api.log('INFO', 'Crypt Library: linked four EventUtil spell calls to version-checked bridge');
            return node;
        }
    }};
}
