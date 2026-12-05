package com.NovaInv;

import cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import net.minecraft.launchwrapper.IClassTransformer;
import net.minecraft.launchwrapper.Launch;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.RemappingClassAdapter;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Map;

public class InventoryOverhaulTransformer implements IClassTransformer {
    private static final String INVENTORY_PLAYER = "net.minecraft.entity.player.InventoryPlayer";

    private static final String CONTAINER_PLAYER = "net.minecraft.inventory.ContainerPlayer";

    private static final String GUI_CONTAINER = "net.minecraft.client.gui.inventory.GuiContainer";

    private static final String GUI_CONTAINER_CREATIVE = "net.minecraft.client.gui.inventory.GuiContainerCreative";

    private static final String GUI_CONTAINER_CREATIVE_CONTAINER = "net.minecraft.client.gui.inventory.GuiContainerCreative$ContainerCreative";

    private static final String GUI_CONTAINER_CREATIVE_SLOT = "net.minecraft.client.gui.inventory.GuiContainerCreative$CreativeSlot";

    private static final String NET_HANDLER_PLAY_SERVER = "net.minecraft.network.NetHandlerPlayServer";

    private static final String CONTAINER = "net.minecraft.inventory.Container";

    private static final String REPLACEMENT_CONTAINER_PLAYER = "com/NovaInv/ContainerPlayerOverwrite";

    private static final String REPLACEMENT_GUI_INVENTORY = "com/NovaInv/GuiInventoryOverwrite";

    private static final String REPLACEMENT_GUI_CONTAINER_CREATIVE = "com/NovaInv/GuiContainerCreativeOverwrite";

    private static final String REPLACEMENT_GUI_CONTAINER_CREATIVE_CONTAINER = "com/NovaInv/GuiContainerCreativeOverwrite$ContainerCreative";

    private static final String REPLACEMENT_GUI_CONTAINER_CREATIVE_SLOT = "com/NovaInv/GuiContainerCreativeOverwrite$CreativeSlot";

    private static final String TARGET_CONTAINER_PLAYER = "net/minecraft/inventory/ContainerPlayer";

    private static final String TARGET_GUI_INVENTORY = "net/minecraft/client/gui/inventory/GuiInventory";

    private static final String TARGET_GUI_CONTAINER_CREATIVE = "net/minecraft/client/gui/inventory/GuiContainerCreative";

    private static final String TARGET_GUI_CONTAINER_CREATIVE_CONTAINER = "net/minecraft/client/gui/inventory/GuiContainerCreative$ContainerCreative";

    private static final String TARGET_GUI_CONTAINER_CREATIVE_SLOT = "net/minecraft/client/gui/inventory/GuiContainerCreative$CreativeSlot";

    private static final String MINECRAFT = "net.minecraft.client.Minecraft";

    private static final String GUI_SCREEN = "net.minecraft.client.gui.GuiScreen";

    //Tinkers Classes to Patch
    private static final String TINKERS_TOOL_STATION_CONTAINER = "tconstruct.tools.inventory.ToolStationContainer";
    private static final String TINKERS_TOOL_FORGE_CONTAINER = "tconstruct.tools.inventory.ToolForgeContainer";
    private static final String TINKERS_SMELTERY_CONTAINER = "tconstruct.smeltery.inventory.SmelteryContainer";
    private static final String TINKERS_PART_BUILDER_CONTAINER = "tconstruct.tools.inventory.PartCrafterContainer";
    private static final String TINKERS_STENCIL_TABLE_CONTAINER = "tconstruct.tools.inventory.PatternShaperContainer";
    private static final String TINKERS_PATTERN_CHEST_CONTAINER = "tconstruct.tools.inventory.PatternChestContainer";

    private static boolean archaicFixDetected;
    private static boolean archaicFixMessagePrinted;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null) {
            return null;
        }

        try {
            //ArchaicFix Mixin conflict fix, should have just did a mixin to disable it...
            if (isCreativeInventoryClass(transformedName) && isArchaicFixPresent()) {
                if (!archaicFixMessagePrinted) {
                    archaicFixMessagePrinted = true;
                    System.out.println("[NovaInventory] ArchaicFix detected. " + "NovaInventory's creative inventory " + "overhaul is disabled.");
                }

                System.out.println("[NovaInventory] Leaving creative class untouched: " + transformedName);

                return basicClass;
            }

            //Extends the slots in the Forge and Tool Station to avoid a crash when opening the inventory
            if (TINKERS_TOOL_STATION_CONTAINER.equals(name) || TINKERS_TOOL_STATION_CONTAINER.equals(transformedName)
                    || TINKERS_TOOL_FORGE_CONTAINER.equals(name) || TINKERS_TOOL_FORGE_CONTAINER.equals(transformedName)) {
                System.out.println("[NovaInventory] Patching Tinkers slot rebuilding: " + transformedName);

                return patchTinkersToolStationContainer(basicClass);
            }

            if (isTinkersSimpleContainer(name) || isTinkersSimpleContainer(transformedName)) {
                System.out.println("[NovaInventory] Patching Tinkers container constructor: " + transformedName);

                return patchTinkersSimpleContainer(basicClass);
            }

            if (TINKERS_SMELTERY_CONTAINER.equals(name) || TINKERS_SMELTERY_CONTAINER.equals(transformedName)) {
                System.out.println("[NovaInventory] Patching Tinkers Smeltery compatibility");

                return patchTinkersSmelteryContainer(basicClass);
            }

            if (INVENTORY_PLAYER.equals(transformedName)) {
                System.out.println("[NovaInventory] InventoryPlayer incoming bytecode: hash=" + java.util.Arrays.hashCode(basicClass) + ", length=" + basicClass.length);

                return patchInventoryPlayer(basicClass);
            }

            if (CONTAINER_PLAYER.equals(transformedName)) {
                System.out.println("[NovaInventory] ContainerPlayer incoming bytecode: hash=" + java.util.Arrays.hashCode(basicClass) + ", length=" + basicClass.length);

                ClassNode debugNode = new ClassNode();
                new ClassReader(basicClass).accept(debugNode, 0);

                System.out.println("[NovaInventory] ContainerPlayer before replacement: " + "name=" + debugNode.name + ", fields=" + debugNode.fields.size() + ", methods=" + debugNode.methods.size());

                for (MethodNode method : debugNode.methods) {
                    System.out.println("[NovaInventory] ContainerPlayer method: " + method.name + method.desc);
                }

                return replaceClass(REPLACEMENT_CONTAINER_PLAYER, TARGET_CONTAINER_PLAYER);
            }

            //ArchaicFix Mixin conflict fix, should have just did a mixin to disable it...
            if (NET_HANDLER_PLAY_SERVER.equals(transformedName)) {
                if (isArchaicFixPresent()) {
                    System.out.println("[NovaInventory] ArchaicFix detected; " + "skipping creative packet slot patch.");

                    return basicClass;
                }

                System.out.println("[NovaInventory] Patching creative inventory " + "packet limit");

                return patchNetHandlerPlayServer(basicClass);
            }

            //Global slot hook for other containers
            if (CONTAINER.equals(transformedName)) {
                System.out.println("[NovaInventory] Patching " + "Container.addSlotToContainer");

                return patchContainerAddSlotToContainer(basicClass);
            }

            //Pager for vanilla blocks only
            if (GUI_CONTAINER.equals(transformedName)) {
                System.out.println("[NovaInventory] Patching GuiContainer " + "inventory pager");

                return patchGuiContainer(basicClass);
            }

            if (GUI_CONTAINER_CREATIVE.equals(transformedName)) {
                System.out.println("[NovaInventory] Replacing GuiContainerCreative");

                return replaceClass(REPLACEMENT_GUI_CONTAINER_CREATIVE, TARGET_GUI_CONTAINER_CREATIVE);
            }

            if (GUI_CONTAINER_CREATIVE_CONTAINER.equals(transformedName)) {
                System.out.println("[NovaInventory] Replacing " + "GuiContainerCreative$ContainerCreative");

                return replaceClass(REPLACEMENT_GUI_CONTAINER_CREATIVE_CONTAINER, TARGET_GUI_CONTAINER_CREATIVE_CONTAINER);
            }

            if (GUI_CONTAINER_CREATIVE_SLOT.equals(transformedName)) {
                System.out.println("[NovaInventory] Replacing " + "GuiContainerCreative$CreativeSlot");

                return replaceClass(REPLACEMENT_GUI_CONTAINER_CREATIVE_SLOT, TARGET_GUI_CONTAINER_CREATIVE_SLOT);
            }

            if (MINECRAFT.equals(transformedName)) {
                System.out.println("[NovaInventory] Patching creative Pick Block hotbar target");

                return patchMinecraftPickBlock(basicClass);
            }

            if (GUI_SCREEN.equals(transformedName)) {
                System.out.println("[NovaInventory] Patching GuiScreen mouse input");

                return patchGuiScreenMouseInput(basicClass);
            }
        }
        catch (Throwable throwable) {
            System.err.println("[NovaInventory] Failed transforming " + transformedName);

            throwable.printStackTrace();

            throw new RuntimeException("[NovaInventory] Critical transformer failure for " + transformedName, throwable);
        }

        return basicClass;
    }

    private static boolean isCreativeInventoryClass(String transformedName) {
        return GUI_CONTAINER_CREATIVE.equals(transformedName) || GUI_CONTAINER_CREATIVE_CONTAINER.equals(transformedName) || GUI_CONTAINER_CREATIVE_SLOT.equals(transformedName);
    }

    //ArchaicFix compact fix...
    private static boolean isArchaicFixPresent() {
        if (archaicFixDetected) {
            return true;
        }

        try {
            if (Launch.classLoader.getResource("mixins.archaicfix.early.json") != null) {
                archaicFixDetected = true;

                System.out.println("[NovaInventory] Detected ArchaicFix through " + "mixins.archaicfix.early.json");

                return true;
            }

            if (Launch.classLoader.getResource("mixins.archaicfix.json") != null) {
                archaicFixDetected = true;

                System.out.println("[NovaInventory] Detected ArchaicFix through " + "mixins.archaicfix.json");

                return true;
            }

            for (URL source : Launch.classLoader.getSources()) {
                String path = source.toString().toLowerCase(Locale.ROOT);

                if (path.contains("archaicfix")) {
                    archaicFixDetected = true;

                    System.out.println("[NovaInventory] Detected ArchaicFix " + "on classpath: " + source);

                    return true;
                }
            }

            Object tweakClasses = Launch.blackboard.get("TweakClasses");

            if (tweakClasses != null && tweakClasses.toString().toLowerCase(Locale.ROOT).contains("archaicfix")) {
                archaicFixDetected = true;

                System.out.println("[NovaInventory] Detected ArchaicFix " + "through TweakClasses");

                return true;
            }
        }
        catch (Throwable throwable) {
            System.err.println("[NovaInventory] Error detecting ArchaicFix");

            throwable.printStackTrace();
        }

        return false;
    }

    //Overrides InventoryPlayer ItemStack[36] allocations to ItemStack[63].
    private byte[] patchInventoryPlayer(byte[] basicClass) {
        ClassNode classNode = new ClassNode();
        ClassReader reader = new ClassReader(basicClass);
        reader.accept(classNode, 0);

        int patchedCount = 0;

        for (MethodNode method : classNode.methods) {
            ListIterator<AbstractInsnNode> iterator = method.instructions.iterator();

            while (iterator.hasNext()) {
                AbstractInsnNode instruction = iterator.next();

                if (!(instruction instanceof IntInsnNode)) {
                    continue;
                }

                IntInsnNode integerInstruction = (IntInsnNode)instruction;
                if (integerInstruction.operand == 36 && isFollowedByItemStackAnewarray(integerInstruction)) {
                    integerInstruction.operand = 63;
                    ++patchedCount;

                    System.out.println("[NovaInventory] Changed InventoryPlayer " + "ItemStack array size 36 -> 63 in " + method.name + method.desc);
                }
            }
        }

        if (patchedCount == 0) {
            System.err.println("[NovaInventory] WARNING: Could not find any " + "InventoryPlayer mainInventory allocations");
        } else {
            System.out.println("[NovaInventory] Patched " + patchedCount + " InventoryPlayer ItemStack[36] allocation(s)");
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);

        classNode.accept(writer);
        return writer.toByteArray();
    }

    private boolean isFollowedByItemStackAnewarray(AbstractInsnNode start) {
        AbstractInsnNode current = start.getNext();

        for (int i = 0; i < 8 && current != null; ++i) {
            if (current instanceof TypeInsnNode) {
                TypeInsnNode typeInstruction = (TypeInsnNode)current;

                if (typeInstruction.getOpcode() == Opcodes.ANEWARRAY) {
                    return true;
                }
            }

            current = current.getNext();
        }

        return false;
    }

    private byte[] replaceClass(String replacementInternalName, String targetInternalName) throws IOException {
        byte[] replacementBytes = readClassBytes(replacementInternalName);

        ClassReader reader = new ClassReader(replacementBytes);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);

        Map<String, String> mappings = new HashMap<String, String>();
        mappings.put(replacementInternalName, targetInternalName);

        mappings.put(REPLACEMENT_CONTAINER_PLAYER, TARGET_CONTAINER_PLAYER);
        mappings.put(REPLACEMENT_GUI_INVENTORY, TARGET_GUI_INVENTORY);
        mappings.put(REPLACEMENT_GUI_CONTAINER_CREATIVE, TARGET_GUI_CONTAINER_CREATIVE);
        mappings.put(REPLACEMENT_GUI_CONTAINER_CREATIVE_CONTAINER, TARGET_GUI_CONTAINER_CREATIVE_CONTAINER);
        mappings.put(REPLACEMENT_GUI_CONTAINER_CREATIVE_SLOT, TARGET_GUI_CONTAINER_CREATIVE_SLOT);

        ClassVisitor remapper = new RemappingClassAdapter(writer, new SimpleRemapper(mappings));
        reader.accept(remapper, ClassReader.EXPAND_FRAMES);

        System.out.println("[NovaInventory] Remapped " + replacementInternalName + " -> " + targetInternalName);

        return writer.toByteArray();
    }

    private byte[] readClassBytes(String internalName) throws IOException {
        String path = "/" + internalName + ".class";

        InputStream stream = InventoryOverhaulTransformer.class.getResourceAsStream(path);
        if (stream == null) {
            throw new IOException("Could not find replacement class resource: " + path);
        }

        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();

            byte[] buffer = new byte[4096];
            int read;

            while ((read = stream.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }

            return output.toByteArray();
        }
        finally {
            stream.close();
        }
    }

    //Server side overrides for the number of slots
    private byte[] patchNetHandlerPlayServer(byte[] basicClass) {
        ClassNode classNode = new ClassNode();
        ClassReader reader = new ClassReader(basicClass);
        reader.accept(classNode, 0);

        int patchedCount = 0;

        for (MethodNode method : classNode.methods) {
            ListIterator<AbstractInsnNode> iterator = method.instructions.iterator();

            while (iterator.hasNext()) {
                AbstractInsnNode instruction = iterator.next();

                if (instruction instanceof IntInsnNode) {
                    IntInsnNode integerInstruction = (IntInsnNode)instruction;

                    if (integerInstruction.operand == 36 && isNearStaticIntCallAndIAdd(integerInstruction)) {
                        integerInstruction.operand = 63;
                        ++patchedCount;
                    }

                    else if (integerInstruction.operand == 45 && methodLooksLikeCreativeInventoryHandler(method)) {
                        integerInstruction.operand = 72;
                        ++patchedCount;
                    }
                }
                else if (instruction instanceof LdcInsnNode) {
                    LdcInsnNode ldcInstruction = (LdcInsnNode)instruction;

                    if (!(ldcInstruction.cst instanceof Integer)) {
                        continue;
                    }

                    int value = ((Integer)ldcInstruction.cst).intValue();

                    if (value == 36 && isNearStaticIntCallAndIAdd(ldcInstruction)) {
                        ldcInstruction.cst = Integer.valueOf(63);

                        ++patchedCount;
                    }

                    else if (value == 45 && methodLooksLikeCreativeInventoryHandler(method)) {
                        ldcInstruction.cst = Integer.valueOf(72);
                        ++patchedCount;
                    }
                }
            }
        }

        if (patchedCount == 0) {
            System.err.println("[NovaInventory] WARNING: Creative packet " + "slot limit was not patched");
        } else {
            System.out.println("[NovaInventory] Creative packet patch count: " + patchedCount);
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        classNode.accept(writer);
        return writer.toByteArray();
    }

    private boolean isNearStaticIntCallAndIAdd(AbstractInsnNode start) {
        if (searchForStaticIntCallAndAdd(start.getNext(), true)) {
            return true;
        }

        return searchForStaticIntCallAndAdd(start.getPrevious(), false);
    }

    private boolean searchForStaticIntCallAndAdd(AbstractInsnNode start, boolean forward) {
        boolean foundStaticIntCall = false;
        boolean foundAdd = false;

        AbstractInsnNode current = start;

        for (int i = 0; i < 12 && current != null; ++i) {
            if (current instanceof MethodInsnNode) {
                MethodInsnNode methodInstruction = (MethodInsnNode)current;

                if (methodInstruction.getOpcode() == Opcodes.INVOKESTATIC && "()I".equals(methodInstruction.desc)) {
                    foundStaticIntCall = true;
                }
            }

            if (current.getOpcode() == Opcodes.IADD) {
                foundAdd = true;
            }

            current = forward ? current.getNext() : current.getPrevious();
        }

        return foundStaticIntCall && foundAdd;
    }

    private boolean methodLooksLikeCreativeInventoryHandler(MethodNode method) {
        if ("processCreativeInventoryAction".equals(method.name) || "func_147344_a".equals(method.name) || method.desc.contains("C10PacketCreativeInventoryAction")) {
            return true;
        }

        boolean hasNegativeSlotCheck = false;
        boolean hasItemStackReference = false;

        ListIterator<AbstractInsnNode> iterator = method.instructions.iterator();

        while (iterator.hasNext()) {
            AbstractInsnNode instruction = iterator.next();

            if (instruction instanceof TypeInsnNode) {
                TypeInsnNode typeInstruction = (TypeInsnNode)instruction;

                if (typeInstruction.desc != null && typeInstruction.desc.contains("ItemStack")) {
                    hasItemStackReference = true;
                }
            }

            if (instruction instanceof MethodInsnNode) {
                MethodInsnNode methodInstruction = (MethodInsnNode)instruction;

                if (methodInstruction.desc != null && methodInstruction.desc.contains("ItemStack")) {
                    hasItemStackReference = true;
                }
            }

            if (instruction.getOpcode() == Opcodes.IFGE || instruction.getOpcode() == Opcodes.IFLT) {
                hasNegativeSlotCheck = true;
            }
        }

        return hasNegativeSlotCheck
                && hasItemStackReference;
    }

    private byte[] patchContainerAddSlotToContainer(byte[] basicClass) {
        ClassNode classNode = new ClassNode();
        ClassReader reader = new ClassReader(basicClass);
        reader.accept(classNode, 0);

        int patchedCount = 0;

        for (MethodNode method : classNode.methods) {
            if (!isContainerAddSlotCandidate(classNode.name, method)) {
                continue;
            }

            ListIterator<AbstractInsnNode> iterator = method.instructions.iterator();

            while (iterator.hasNext()) {
                AbstractInsnNode instruction = iterator.next();
                if (instruction.getOpcode() != Opcodes.ARETURN) {
                    continue;
                }

                Type[] arguments = Type.getArgumentTypes(method.desc);
                if (arguments.length != 1 || arguments[0].getSort() != Type.OBJECT) {
                    continue;
                }

                String hookDescriptor = "(L" + classNode.name + ";" + arguments[0].getDescriptor() + ")V";

                InsnList injection = new InsnList();
                injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
                injection.add(new VarInsnNode(Opcodes.ALOAD, 1));

                injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/NovaInv/InventoryContainerHooks", "onSlotAdded", hookDescriptor));

                method.instructions.insertBefore(instruction, injection);

                ++patchedCount;

                System.out.println("[NovaInventory] Injected Container slot hook: " + hookDescriptor);
            }
        }

        if (patchedCount == 0) {
            System.err.println("[NovaInventory] WARNING: Could not patch " + "Container.addSlotToContainer");
        } else {
            System.out.println("[NovaInventory] Container slot-hook count: " + patchedCount);
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);

        classNode.accept(writer);
        return writer.toByteArray();
    }

    private boolean isContainerAddSlotCandidate(String owner, MethodNode method) {
        if ((method.access & Opcodes.ACC_STATIC) != 0) {
            return false;
        }

        String mappedName;

        try {
            mappedName = FMLDeobfuscatingRemapper.INSTANCE.mapMethodName(owner, method.name, method.desc);
        }
        catch (Throwable ignored) {
            mappedName = method.name;
        }

        boolean correctName = "addSlotToContainer".equals(method.name) || "func_75146_a".equals(method.name) || "addSlotToContainer".equals(mappedName) || "func_75146_a".equals(mappedName);
        if (!correctName) {
            return false;
        }

        Type[] arguments = Type.getArgumentTypes(method.desc);
        Type returnType = Type.getReturnType(method.desc);

        return arguments.length == 1 && arguments[0].getSort() == Type.OBJECT && returnType.getSort() == Type.OBJECT && arguments[0].equals(returnType);
    }

    private byte[] patchGuiContainer(byte[] basicClass) {
        ClassNode classNode = new ClassNode();
        ClassReader reader = new ClassReader(basicClass);
        reader.accept(classNode, 0);

        String guiTypeDescriptor = "L" + classNode.name + ";";
        String singleGuiArgumentDescriptor = "(" + guiTypeDescriptor + ")V";
        String mouseClickedHookDescriptor = "(" + guiTypeDescriptor + "III)Z";

        int patchedCount = 0;
        boolean patchedDrawScreen = false;
        boolean patchedMouseClicked = false;

        for (MethodNode method : classNode.methods) {
            if (isGuiContainerDrawScreen(classNode.name, method)) {
                System.out.println("[NovaInventory] Found GuiContainer.drawScreen: " + method.name + method.desc);

                InsnList updateInjection = new InsnList();
                updateInjection.add(new VarInsnNode(Opcodes.ALOAD, 0));
                updateInjection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/NovaInv/GuiContainerInventoryPager", "updateSlots", singleGuiArgumentDescriptor));

                AbstractInsnNode first = getFirstRealInstruction(method);

                if (first != null) {
                    method.instructions.insertBefore(first, updateInjection);
                } else {
                    method.instructions.insert(updateInjection);
                }

                ++patchedCount;
                patchedDrawScreen = true;

                boolean scrollbarInjected = false;

                ListIterator<AbstractInsnNode> iterator = method.instructions.iterator();
                while (iterator.hasNext()) {
                    AbstractInsnNode instruction = iterator.next();
                    if (!isGL11PopMatrixCall(instruction)) {
                        continue;
                    }

                    InsnList scrollbarInjection = new InsnList();
                    scrollbarInjection.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    scrollbarInjection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/NovaInv/GuiContainerInventoryPager", "drawScrollbar", singleGuiArgumentDescriptor));
                    method.instructions.insert(instruction, scrollbarInjection);

                    ++patchedCount;
                    scrollbarInjected = true;
                    break;
                }

                if (!scrollbarInjected) {
                    System.err.println("[NovaInventory] WARNING: Could not find " + "GL11.glPopMatrix in GuiContainer.drawScreen");
                }
            }

            else if (isGuiContainerMouseClicked(classNode.name, method)) {
                System.out.println("[NovaInventory] Found GuiContainer.mouseClicked: " + method.name + method.desc);

                LabelNode continueLabel = new LabelNode();

                InsnList clickInjection = new InsnList();
                clickInjection.add(new VarInsnNode(Opcodes.ALOAD, 0));
                clickInjection.add(new VarInsnNode(Opcodes.ILOAD, 1));
                clickInjection.add(new VarInsnNode(Opcodes.ILOAD, 2));
                clickInjection.add(new VarInsnNode(Opcodes.ILOAD, 3));
                clickInjection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/NovaInv/GuiContainerInventoryPager", "mouseClicked", mouseClickedHookDescriptor));
                clickInjection.add(new JumpInsnNode(Opcodes.IFEQ, continueLabel));
                clickInjection.add(new InsnNode(Opcodes.RETURN));
                clickInjection.add(continueLabel);

                AbstractInsnNode first = getFirstRealInstruction(method);

                if (first != null) {
                    method.instructions.insertBefore(first, clickInjection);
                } else {
                    method.instructions.insert(clickInjection);
                }

                ++patchedCount;
                patchedMouseClicked = true;
            }
        }

        if (!patchedDrawScreen) {
            System.err.println("[NovaInventory] WARNING: " + "GuiContainer.drawScreen was not patched");
        }

        if (!patchedMouseClicked) {
            System.err.println("[NovaInventory] WARNING: " + "GuiContainer.mouseClicked was not patched");
        }

        System.out.println("[NovaInventory] GuiContainer patch result: draw=" + patchedDrawScreen + ", click=" + patchedMouseClicked + ", injections=" + patchedCount);

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);

        classNode.accept(writer);
        return writer.toByteArray();
    }

    private boolean isGuiContainerDrawScreen(String owner, MethodNode method) {
        return methodNameMatches(owner, method, "drawScreen", "func_73863_a") && "(IIF)V".equals(method.desc);
    }

    private boolean isGuiContainerMouseClicked(String owner, MethodNode method) {
        return methodNameMatches(owner, method, "mouseClicked", "func_73864_a") && "(III)V".equals(method.desc);
    }

    private boolean isGL11PopMatrixCall(AbstractInsnNode instruction) {
        if (!(instruction instanceof MethodInsnNode)) {
            return false;
        }

        MethodInsnNode methodInstruction = (MethodInsnNode)instruction;

        return "org/lwjgl/opengl/GL11".equals(methodInstruction.owner) && "glPopMatrix".equals(methodInstruction.name) && "()V".equals(methodInstruction.desc);
    }

    private AbstractInsnNode getFirstRealInstruction(MethodNode method) {
        AbstractInsnNode instruction = method.instructions.getFirst();

        while (instruction != null) {
            int type = instruction.getType();
            if (type != AbstractInsnNode.LABEL && type != AbstractInsnNode.LINE && type != AbstractInsnNode.FRAME) {
                return instruction;
            }

            instruction = instruction.getNext();
        }

        return null;
    }

    private String mapMethodName(String ownerInternalName, MethodNode method) {
        try {
            return FMLDeobfuscatingRemapper.INSTANCE.mapMethodName(ownerInternalName, method.name, method.desc);
        }
        catch (Throwable ignored) {
            return method.name;
        }
    }

    private boolean methodNameMatches(String ownerInternalName, MethodNode method, String mcpName, String srgName) {
        if (method.name.equals(mcpName) || method.name.equals(srgName)) {
            return true;
        }

        String mappedName = mapMethodName(ownerInternalName, method);
        if (mappedName.equals(mcpName) || mappedName.equals(srgName)) {
            return true;
        }

        String mappedWithDeobfuscatedOwner = mapMethodName("net/minecraft/client/gui/inventory/GuiContainer", method);

        return mappedWithDeobfuscatedOwner.equals(mcpName) || mappedWithDeobfuscatedOwner.equals(srgName);
    }

    //ArchaicFix compact broke the pick block functionality in creative mode...
    private byte[] patchMinecraftPickBlock(byte[] basicClass) {
        ClassNode classNode = new ClassNode();
        ClassReader reader = new ClassReader(basicClass);
        reader.accept(classNode, 0);

        int patchedCount = 0;

        for (MethodNode method : classNode.methods) {
            boolean possiblePickBlockMethod = "middleClickMouse".equals(method.name) || "func_147112_ai".equals(method.name) || methodContainsPickBlockSlotCalculation(method);
            if (!possiblePickBlockMethod) {
                continue;
            }

            AbstractInsnNode instruction = method.instructions.getFirst();
            while (instruction != null) {
                AbstractInsnNode nextInstruction = instruction.getNext();
                if (instruction instanceof IntInsnNode) {
                    IntInsnNode intInstruction = (IntInsnNode)instruction;

                    //Finds inventoryContainer.size() - 9 and replaces the 9 with 36
                    if (intInstruction.operand == 9) {
                        AbstractInsnNode previous = getPreviousRealInstruction(instruction);
                        AbstractInsnNode next = getNextRealInstruction(instruction);

                        if (previous instanceof MethodInsnNode && next != null && next.getOpcode() == Opcodes.ISUB) {

                            MethodInsnNode sizeCall = (MethodInsnNode)previous;
                            if (isListSizeCall(sizeCall)) {
                                method.instructions.insertBefore(instruction, new InsnNode(Opcodes.POP));
                                intInstruction.operand = 36;
                                method.instructions.remove(next);
                                ++patchedCount;

                                System.out.println("[NovaInventory] Changed Pick Block " + "hotbar base from size-9 to 36 in " + method.name + method.desc);

                                break;
                            }
                        }
                    }
                }

                instruction = nextInstruction;
            }
        }

        if (patchedCount == 0) {
            System.err.println("[NovaInventory] WARNING: Could not patch creative " + "Pick Block hotbar calculation");
        } else {
            System.out.println("[NovaInventory] Patched creative Pick Block calculation(s): " + patchedCount);
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        classNode.accept(writer);
        return writer.toByteArray();
    }

    private boolean methodContainsPickBlockSlotCalculation(MethodNode method) {
        if (!"()V".equals(method.desc)) {
            return false;
        }

        for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext()) {
            if (!(instruction instanceof IntInsnNode)) {
                continue;
            }

            IntInsnNode intInstruction = (IntInsnNode)instruction;

            if (intInstruction.operand != 9) {
                continue;
            }

            AbstractInsnNode previous = getPreviousRealInstruction(instruction);
            AbstractInsnNode next = getNextRealInstruction(instruction);

            if (previous instanceof MethodInsnNode && next != null && next.getOpcode() == Opcodes.ISUB && isListSizeCall((MethodInsnNode)previous)) {
                return true;
            }
        }

        return false;
    }

    private boolean isListSizeCall(MethodInsnNode method) {
        return "java/util/List".equals(method.owner) && "size".equals(method.name) && "()I".equals(method.desc);
    }

    private AbstractInsnNode getPreviousRealInstruction(AbstractInsnNode instruction) {
        AbstractInsnNode current = instruction.getPrevious();
        while (current != null) {
            int type = current.getType();

            if (type != AbstractInsnNode.LABEL && type != AbstractInsnNode.LINE && type != AbstractInsnNode.FRAME) {
                return current;
            }

            current = current.getPrevious();
        }

        return null;
    }

    private AbstractInsnNode getNextRealInstruction(AbstractInsnNode instruction) {
        AbstractInsnNode current = instruction.getNext();
        while (current != null) {

            int type = current.getType();
            if (type != AbstractInsnNode.LABEL && type != AbstractInsnNode.LINE && type != AbstractInsnNode.FRAME) {
                return current;
            }

            current = current.getNext();
        }

        return null;
    }

    private byte[] patchGuiScreenMouseInput(byte[] basicClass) {
        ClassNode classNode = new ClassNode();
        ClassReader reader = new ClassReader(basicClass);
        reader.accept(classNode, 0);

        boolean patched = false;

        for (MethodNode method : classNode.methods) {
            if (!isGuiScreenHandleMouseInput(classNode.name, method)) {
                continue;
            }

            //System.out.println("[NovaInventory] Found GuiScreen.handleMouseInput: " + method.name + method.desc);

            InsnList injection = new InsnList();
            injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
            injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/NovaInv/NovaGuiMouseHook", "handleMouseInput", "(Ljava/lang/Object;)V"));

            AbstractInsnNode first = getFirstRealInstruction(method);

            if (first != null) {
                method.instructions.insertBefore(first, injection);
            } else {
                method.instructions.insert(injection);
            }

            patched = true;
            break;
        }

        if (!patched) {
            System.err.println("[NovaInventory] WARNING: " + "GuiScreen.handleMouseInput was not patched");
        } else {
            System.out.println("[NovaInventory] Patched GuiScreen.handleMouseInput");
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        classNode.accept(writer);

        return writer.toByteArray();
    }

    private boolean isGuiScreenHandleMouseInput(String owner, MethodNode method) {
        if (!"()V".equals(method.desc)) {
            return false;
        }

        if ("handleMouseInput".equals(method.name) || "func_146274_d".equals(method.name)) {
            return true;
        }

        String mappedName;
        try {
            mappedName = FMLDeobfuscatingRemapper.INSTANCE.mapMethodName(owner, method.name, method.desc);
        }
        catch (Throwable ignored) {
            mappedName = method.name;
        }

        return "handleMouseInput".equals(mappedName) || "func_146274_d".equals(mappedName);
    }

    private byte[] patchTinkersToolStationContainer(byte[] basicClass) {
        ClassNode classNode = new ClassNode();
        new ClassReader(basicClass).accept(classNode, 0);

        int initializeHooks = 0;
        int resetHooks = 0;

        String initializeDescriptor = "(Lnet/minecraft/entity/player/InventoryPlayer;" + "Ltconstruct/tools/logic/ToolStationLogic;)V";

        for (MethodNode method : classNode.methods) {
            if ((method.access & Opcodes.ACC_STATIC) != 0) {
                continue;
            }

            String mappedDescriptor = FMLDeobfuscatingRemapper.INSTANCE.mapMethodDesc(method.desc);
            boolean initializeMethod = "initializeContainer".equals(method.name) && (initializeDescriptor.equals(method.desc) || initializeDescriptor.equals(mappedDescriptor));
            boolean resetMethod = "resetSlots".equals(method.name) && "([I[I)V".equals(method.desc);
            if (!initializeMethod && !resetMethod) {
                continue;
            }

            AbstractInsnNode[] instructions = method.instructions.toArray();
            for (AbstractInsnNode instruction : instructions) {
                if (instruction.getOpcode() != Opcodes.RETURN) {
                    continue;
                }

                InsnList injection = new InsnList();
                injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
                injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/NovaInv/NovaInventoryTinkersConstructCompatibility", "afterSlotsBuilt", "(Ljava/lang/Object;)V"));
                method.instructions.insertBefore(instruction, injection);
                if (initializeMethod) {
                    initializeHooks++;
                } else {
                    resetHooks++;
                }
            }
        }

        if (initializeHooks == 0 || resetHooks == 0) {
            throw new IllegalStateException("[NovaInventory] Tinkers compatibility patch failed for " + classNode.name + ": initialize=" + initializeHooks + ", reset=" + resetHooks);
        }

        //System.out.println("[NovaInventory] Tinkers hooks installed: class=" + classNode.name + ", initialize=" + initializeHooks + ", reset=" + resetHooks);

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        classNode.accept(writer);
        return writer.toByteArray();
    }

    private byte[] patchTinkersSimpleContainer(byte[] basicClass) {
        ClassNode classNode = new ClassNode();
        new ClassReader(basicClass).accept(classNode, 0);
        int hookCount = 0;

        for (MethodNode method : classNode.methods) {
            if (!"<init>".equals(method.name)) {
                continue;
            }

            String mappedDescriptor = FMLDeobfuscatingRemapper.INSTANCE.mapMethodDesc(method.desc);
            Type[] arguments = Type.getArgumentTypes(mappedDescriptor);

            if (arguments.length != 2 || arguments[0].getSort() != Type.OBJECT || !"net/minecraft/entity/player/InventoryPlayer".equals(arguments[0].getInternalName())) {
                continue;
            }

            AbstractInsnNode[] instructions = method.instructions.toArray();
            for (AbstractInsnNode instruction : instructions) {
                if (instruction.getOpcode() != Opcodes.RETURN) {
                    continue;
                }

                InsnList injection = new InsnList();
                injection.add(new VarInsnNode(Opcodes.ALOAD, 0));
                injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/NovaInv/NovaInventoryTinkersConstructCompatibility", "afterSimpleContainerBuilt", "(Ljava/lang/Object;)V"));
                method.instructions.insertBefore(instruction, injection);

                hookCount++;
            }
        }

        if (hookCount == 0) {
            throw new IllegalStateException("[NovaInventory] Could not patch Tinkers constructor: " + classNode.name);
        }

        //System.out.println("[NovaInventory] Tinkers constructor hooks installed: " + classNode.name + ", hooks=" + hookCount);

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        classNode.accept(writer);
        return writer.toByteArray();
    }

    private static boolean isTinkersSimpleContainer(String className) {
        return TINKERS_PART_BUILDER_CONTAINER.equals(className) || TINKERS_STENCIL_TABLE_CONTAINER.equals(className) || TINKERS_PATTERN_CHEST_CONTAINER.equals(className);
    }

    private byte[] patchTinkersSmelteryContainer(byte[] basicClass) {
        ClassNode classNode = new ClassNode();
        new ClassReader(basicClass).accept(classNode, 0);

        int constructorHooks = 0;
        int synchronizationPatches = 0;
        int mergePatches = 0;

        for (MethodNode method : classNode.methods) {
            String mappedDescriptor = FMLDeobfuscatingRemapper.INSTANCE.mapMethodDesc(method.desc);

            String mappedMethodName = FMLDeobfuscatingRemapper.INSTANCE.mapMethodName(classNode.name, method.name, method.desc);

            if ("<init>".equals(method.name) && ("(Lnet/minecraft/entity/player/InventoryPlayer;" + "Ltconstruct/smeltery/logic/SmelteryLogic;)V").equals(mappedDescriptor)) {
                AbstractInsnNode[] instructions = method.instructions.toArray();
                for (AbstractInsnNode instruction : instructions) {
                    if (instruction.getOpcode() != Opcodes.RETURN) {
                        continue;
                    }

                    InsnList injection = new InsnList();
                    injection.add(new VarInsnNode(Opcodes.ALOAD, 0));

                    injection.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/NovaInv/NovaInventoryTinkersSmelteryCompatibility", "afterConstructor", "(Ljava/lang/Object;)V"));
                    method.instructions.insertBefore(instruction, injection);

                    constructorHooks++;
                }
            }

            else if ("()V".equals(method.desc) && ("detectAndSendChanges".equals(method.name) || "func_75142_b".equals(method.name) || "func_75142_b".equals(mappedMethodName))) {
                method.instructions.clear();
                method.tryCatchBlocks.clear();
                method.localVariables = null;

                LabelNode finish = new LabelNode();
                InsnList body = new InsnList();
                body.add(new VarInsnNode(Opcodes.ALOAD, 0));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/NovaInv/NovaInventoryTinkersSmelteryCompatibility", "isCapacityUnchanged", "(Ljava/lang/Object;)Z"));

                body.add(new JumpInsnNode(Opcodes.IFEQ, finish));
                body.add(new VarInsnNode(Opcodes.ALOAD, 0));

                body.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, classNode.superName, method.name, method.desc));
                body.add(finish);

                body.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
                body.add(new InsnNode(Opcodes.RETURN));

                method.instructions.add(body);
                synchronizationPatches++;
            }

            else if ("(Lnet/minecraft/item/ItemStack;IIZ)Z".equals(mappedDescriptor) && ("mergeItemStack".equals(method.name) || "func_75135_a".equals(method.name) || "func_75135_a".equals(mappedMethodName))) {
                method.instructions.clear();
                method.tryCatchBlocks.clear();
                method.localVariables = null;

                InsnList body = new InsnList();

                body.add(new VarInsnNode(Opcodes.ALOAD, 0));
                body.add(new VarInsnNode(Opcodes.ALOAD, 1));
                body.add(new VarInsnNode(Opcodes.ILOAD, 2));
                body.add(new VarInsnNode(Opcodes.ILOAD, 3));
                body.add(new VarInsnNode(Opcodes.ILOAD, 4));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/NovaInv/NovaInventoryTinkersSmelteryCompatibility", "mergeItemStack", "(Ljava/lang/Object;" + "Ljava/lang/Object;IIZ)Z"));
                body.add(new InsnNode(Opcodes.IRETURN));

                method.instructions.add(body);
                mergePatches++;
            }
        }

        if (constructorHooks == 0 || synchronizationPatches != 1 || mergePatches != 1) {
            throw new IllegalStateException("[NovaInventory] Smeltery compatibility patch failed: " + "constructor=" + constructorHooks + ", synchronization=" + synchronizationPatches + ", merge=" + mergePatches);
        }

        //System.out.println("[NovaInventory] Smeltery compatibility installed: " + "constructor=" + constructorHooks + ", synchronization=" + synchronizationPatches + ", merge=" + mergePatches);

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        classNode.accept(writer);
        return writer.toByteArray();
    }
}