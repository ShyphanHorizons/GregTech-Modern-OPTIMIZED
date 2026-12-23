package com.gregtechceu.gtceu.api.placeholder;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.placeholder.exceptions.PlaceholderException;
import com.gregtechceu.gtceu.api.placeholder.exceptions.UnclosedBracketException;
import com.gregtechceu.gtceu.api.placeholder.exceptions.UnexpectedBracketException;
import com.gregtechceu.gtceu.api.placeholder.exceptions.UnknownPlaceholderException;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.client.renderer.monitor.IMonitorRenderer;
import com.gregtechceu.gtceu.utils.GTUtil;
import com.gregtechceu.gtceu.utils.lang.FormattingUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.ResourceLocationException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.*;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import org.jetbrains.annotations.Nullable;

import java.util.*;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class PlaceholderHandler {

    private static final char ARG_SEPARATOR = ' ';
    private static final char PLACEHOLDER_BEGIN = '{';
    private static final char PLACEHOLDER_END = '}';
    private static final char ESCAPE = '\\';
    private static final char LITERAL_ESCAPE = '"';
    private static final char SINGLE_ESCAPE = '\'';
    private static final char NEWLINE = '\n';
    private static final char ESCAPED_NEWLINE = 'n';

    @OnlyIn(Dist.CLIENT)
    private static final class RendererHolder {

        public static final Map<String, IPlaceholderRenderer> renderers = new HashMap<>();
    }

    @OnlyIn(Dist.CLIENT)
    public static void addRenderer(String id, IPlaceholderRenderer renderer) {
        RendererHolder.renderers.put(id, renderer);
    }

    @OnlyIn(Dist.CLIENT)
    public static @Nullable IMonitorRenderer getRenderer(String id, CompoundTag renderData) {
        if (!RendererHolder.renderers.containsKey(id)) {
            GTCEu.LOGGER.warn("Attempt to access a placeholder renderer that doesn't exist ({})", id);
            return null;
        }
        IPlaceholderRenderer renderer = RendererHolder.renderers.get(id);
        CompoundTag tag = renderData.copy();
        return (machine, group,
                partialTick, poseStack, buffer,
                packedLight, packedOverlay) -> renderer.render(
                        machine, group,
                        partialTick, poseStack, buffer,
                        packedLight, packedOverlay, tag);
    }

    public static @Nullable ResourceKey<Placeholder> toId(String placeholder) {
        try {
            return ResourceKey.create(GTRegistries.Keys.PLACEHOLDER,
                    GTCEu.id(FormattingUtil.toLowerCaseUnderscore(placeholder)));
        } catch (ResourceLocationException e) {
            return null;
        }
    }

    public static MultiLineComponent processPlaceholder(List<MultiLineComponent> placeholder,
                                                        PlaceholderContext context) throws PlaceholderException {
        var id = toId(placeholder.getFirst().toString());
        if (id == null) throw new UnknownPlaceholderException(placeholder.getFirst().toString());
        var holder = context.holderLookup().holder(id);
        if (holder.isEmpty()) throw new UnknownPlaceholderException(placeholder.getFirst().toString());
        if (context.level().isClientSide &&
                !holder.get().value().isView())
            GTCEu.LOGGER.warn("Placeholder processing is running on client instead of server!");
        return holder.get().value().apply(context,
                placeholder.subList(1, placeholder.size()));
    }

    public static MultiLineComponent processPlaceholders(String s, PlaceholderContext ctx) {
        if (ctx.level().isClientSide)
            GTCEu.LOGGER.warn("Placeholder processing is running on client instead of server!");
        List<Exception> exceptions = new ArrayList<>();
        boolean escape = false;
        boolean escapeNext = false;
        boolean literalEscape = false;
        boolean lineBeginningWhitespace = true;
        int singleEscapes = 0;
        char prev = '\0';
        int line = 1;
        int symbol = 1;
        Stack<List<MultiLineComponent>> stack = new Stack<>();
        stack.push(GTUtil.list(MultiLineComponent.empty()));
        for (char c : s.toCharArray()) {
            if (!exceptions.isEmpty()) break;
            if (c == '\'' && prev == '[') {
                singleEscapes++;
                symbol++;
                prev = '\0';
                continue;
            }
            if (c == ']' && prev == '\'') {
                singleEscapes--;
                if (singleEscapes < 0) {
                    exceptions.add(new UnexpectedBracketException());
                }
                symbol++;
                stack.peek().getLast().append(c);
                prev = c;
                continue;
            } else if (prev == '\'') stack.peek().getLast().append('\'');
            if (escape || ((literalEscape || singleEscapes > 0) && c != LITERAL_ESCAPE && c != SINGLE_ESCAPE)) {
                if (c == ESCAPED_NEWLINE && !literalEscape && singleEscapes == 0) {
                    stack.peek().getLast().appendNewline();
                    line++;
                    lineBeginningWhitespace = true;
                    symbol = 0;
                } else if (c != NEWLINE) {
                    lineBeginningWhitespace = false;
                    stack.peek().getLast().append(c);
                } else lineBeginningWhitespace = false;
            } else {
                switch (c) {
                    case ESCAPE -> escapeNext = true;
                    case LITERAL_ESCAPE -> literalEscape = !literalEscape;
                    case NEWLINE -> {
                        stack.peek().getLast().appendNewline();
                        line++;
                        lineBeginningWhitespace = true;
                        symbol = 0;
                    }
                    case ARG_SEPARATOR -> {
                        if (stack.size() == 1) stack.peek().getLast().append(c);
                        else if (!lineBeginningWhitespace) stack.peek().add(MultiLineComponent.empty());
                    }
                    case PLACEHOLDER_BEGIN -> {
                        lineBeginningWhitespace = false;
                        stack.push(GTUtil.list(MultiLineComponent.empty()));
                    }
                    case PLACEHOLDER_END -> {
                        lineBeginningWhitespace = false;
                        List<MultiLineComponent> placeholder = stack.pop();
                        try {
                            if (stack.isEmpty()) throw new UnexpectedBracketException();
                            MultiLineComponent result = processPlaceholder(placeholder, ctx);
                            if (result.isIgnoreSpaces() || stack.size() == 1) {
                                stack.peek().getLast().append(result);
                            } else {
                                for (int i = 0; i < result.size(); i++) {
                                    MutableComponent component = result.get(i);
                                    component.visit((style, string) -> {
                                        String[] split = string.split(String.valueOf(ARG_SEPARATOR));
                                        for (int j = 0; j < split.length; j++) {
                                            String idk = split[j];
                                            stack.peek().getLast()
                                                    .append(MultiLineComponent.literal(idk).withStyle(style));
                                            if (j == split.length - 1) continue;
                                            if (stack.size() == 1) {
                                                stack.peek().getLast().append(ARG_SEPARATOR);
                                            } else {
                                                stack.peek().add(MultiLineComponent.empty());
                                            }
                                        }
                                        return Optional.empty();
                                    }, component.getStyle());
                                    if (i != result.size() - 1) stack.peek().getLast().appendNewline();
                                }
                            }
                        } catch (PlaceholderException e) {
                            exceptions.add(e);
                            e.setLineInfo(line, symbol);
                        }
                    }
                    default -> {
                        lineBeginningWhitespace = false;
                        if (c != SINGLE_ESCAPE) stack.peek().getLast().append(c);
                    }
                }
                if (stack.isEmpty()) break;
            }
            escape = escapeNext;
            escapeNext = false;
            symbol++;
            prev = c;
        }
        if (stack.size() > 1) {
            PlaceholderException exception = new UnclosedBracketException();
            exception.setLineInfo(line, symbol);
            exceptions.add(exception);
        }
        if (exceptions.isEmpty()) {
            MultiLineComponent out = stack.peek().stream().reduce(MultiLineComponent.empty(),
                    MultiLineComponent::append);
            if (out.toString().length() > 16000) return MultiLineComponent.literal("Output too long");
            return out;
        }
        MultiLineComponent out = MultiLineComponent.empty();
        exceptions.forEach(exception -> {
            out.append(exception.getMessage());
            out.appendNewline();
        });
        return out.withStyle(ChatFormatting.DARK_RED);
    }

}
