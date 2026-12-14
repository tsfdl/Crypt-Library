// Fix loads EventUtil during Mixin selection. A Mixin on it is too late, and
// wrapping the callers instead would report casts rejected inside the relay.
function initializeCoreMod() {
    var api = Java.type('net.minecraftforge.coremod.api.ASMAPI');
    var op = Java.type('org.objectweb.asm.Opcodes');
    var Call = Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var spell = 'com/Polarice3/Goety/api/magic/ISpell';
    var stack = 'Lnet/minecraft/world/item/ItemStack;';
    var args = 'Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;' + stack;
    var end = 'Lcom/Polarice3/Goety/common/magic/SpellStat;)V';
    var specs = [ ['redirectStartSpell', 'startSpell', ''], ['redirectUseSpell', 'useSpell', 'I'],
                  ['redirectSpellResult', 'SpellResult', ''], ['redirectStopSpell', 'stopSpell', stack + 'I'] ];
    function match(node, spec) {
        var tail = args + spec[2] + end;
        var desc = '(L' + spell + ';' + tail;
        var hit = null;
        for (var i = 0; i < node.methods.size(); i++) {
            var m = node.methods.get(i);
            if (!spec[0].equals(m.name) || !desc.equals(m.desc) || !(m.access & op.ACC_STATIC)) continue;
            for (var insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() !== op.INVOKEINTERFACE || !insn.itf || !spell.equals(insn.owner) ||
                    !spec[1].equals(insn.name) || !('(' + tail).equals(insn.desc)) continue;
                if (hit !== null) return null;
                // The receiver becomes the first static argument; no frame or stack height changes.
                hit = { list: m.instructions, oldCall: insn, newCall: new Call(op.INVOKESTATIC,
                    'com/tsfdl/cryptlibrary/RevelationCastBridge', spec[1], desc, false) };
            }
        }
        return hit;
    }
    return { 'crypt_library_revelation_cast': {
        'target': { 'type': 'CLASS', 'name': 'com.mega.revelationfix.util.EventUtil' },
        'transformer': function(node) {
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
