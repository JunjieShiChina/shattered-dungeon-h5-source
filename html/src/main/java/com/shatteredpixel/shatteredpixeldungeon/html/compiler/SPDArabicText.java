// SPDX-License-Identifier: GPL-3.0-or-later
package com.shatteredpixel.shatteredpixeldungeon.html.compiler;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.Instruction;
import org.teavm.model.MethodHolder;
import org.teavm.model.Program;
import org.teavm.model.ReferenceCache;
import org.teavm.model.instructions.StringConstantInstruction;
import org.teavm.parsing.ClassRefsRenamer;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

/** Supplies the Unicode block operations missing from TeaVM 0.15 for Arabic text layout. */
public class SPDArabicText implements TeaVMPlugin, ClassHolderTransformer {

	@Override
	public void install(TeaVMHost host) {
		host.add(this);
	}

	@Override
	public void transformClass(ClassHolder cls, ClassHolderTransformerContext context) {
		if (!cls.getName().equals("com.shatteredpixel.shatteredpixeldungeon.messages.ArabicUtils")) {
			return;
		}
		ClassRefsRenamer renamer = new ClassRefsRenamer(new ReferenceCache(), name ->
				name.equals("java.lang.Character$UnicodeBlock")
						? "com.shatteredpixel.shatteredpixeldungeon.html.ArabicUnicodeBlock" : name);
		for (MethodHolder method : cls.getMethods()) {
			Program program = method.getProgram();
			if (program != null) {
				renamer.rename(program);
				replaceBlockPattern(program);
			}
		}
	}

	private static void replaceBlockPattern(Program program) {
		for (int index = 0; index < program.basicBlockCount(); index++) {
			for (Instruction instruction : program.basicBlockAt(index)) {
				if (instruction instanceof StringConstantInstruction constant
						&& constant.getConstant().equals("\\p{InArabic}|\\p{InARABIC_PRESENTATION_FORMS_B}")) {
					constant.setConstant("[\u0600-\u06ff\ufe70-\ufeff]");
				}
			}
		}
	}
}
