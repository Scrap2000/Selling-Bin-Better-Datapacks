package net.mcreator.sellingbinbetterdatapacks;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.wdiscute.sellingbin.SBConfig;
import com.wdiscute.sellingbin.bin.Currency;
import com.wdiscute.sellingbin.registry.SBDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import java.util.*;

/** Read-only server-side tools. No sale callbacks, inventory changes or client classes. */
@EventBusSubscriber(modid = "selling_bin_better_datapacks")
public final class DebugCommands {
    private DebugCommands() {}
    private static final int MAX_LINES = 80;
    @FunctionalInterface private interface Task { void run(CommandSourceStack src, ServerPlayer player, ItemStack stack); }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var root = Commands.literal("betterdatapacks").requires(s -> s.hasPermission(2));
        root.executes(c -> { say(c.getSource(), "Hold an item. Commands: inspect, components, read, evaluate, price, validate, effects, enchantments, durability, variables, cache"); return 1; });
        root.then(Commands.literal("inspect").executes(c -> held(c, (s,p,i) -> components(s,p,i,true))));
        root.then(Commands.literal("components").executes(c -> held(c, (s,p,i) -> components(s,p,i,false))));
        root.then(Commands.literal("read").then(Commands.argument("component", ResourceLocationArgument.id())
            .executes(c -> held(c, (s,p,i) -> read(s,p,i,ResourceLocationArgument.getId(c,"component").toString(),"")))
            .then(Commands.argument("path", StringArgumentType.greedyString())
                .executes(c -> held(c, (s,p,i) -> read(s,p,i,ResourceLocationArgument.getId(c,"component").toString(),StringArgumentType.getString(c,"path")))))));
        root.then(Commands.literal("evaluate").then(Commands.argument("expression", StringArgumentType.greedyString())
            .executes(c -> held(c,(s,p,i) -> evaluate(s,p,i,StringArgumentType.getString(c,"expression"),null)))));
        root.then(Commands.literal("evaluate_value").then(Commands.argument("component", ResourceLocationArgument.id())
            .then(Commands.argument("path", StringArgumentType.string())
                .then(Commands.argument("expression", StringArgumentType.greedyString())
                    .executes(c -> held(c,(s,p,i) -> {
                        Tag t = NBTPathReader.read(ComponentReader.read(i,ResourceLocationArgument.getId(c,"component").toString(),null,p),StringArgumentType.getString(c,"path"));
                        if (t == null) throw new IllegalArgumentException("Component/path missing");
                        evaluate(s,p,i,StringArgumentType.getString(c,"expression"),t);
                    }))))));
        root.then(Commands.literal("price").executes(c -> held(c,(s,p,i) -> price(s,p,i,false))));
        root.then(Commands.literal("validate").executes(c -> held(c,(s,p,i) -> price(s,p,i,true))));
        root.then(Commands.literal("effects").executes(c -> held(c,(s,p,i) -> effects(s,i))));
        root.then(Commands.literal("enchantments").executes(c -> held(c,(s,p,i) -> enchantments(s,i))));
        root.then(Commands.literal("durability").executes(c -> held(c,(s,p,i) -> {
            var v = ItemVariables.read(i);
            for (String k : List.of("damage","max_damage","durability","durability_percent","damage_percent","is_damageable","is_unbreakable")) say(s,k+": "+v.get(k));
        })));
        root.then(Commands.literal("variables").executes(c -> held(c,(s,p,i) -> new TreeMap<>(ItemVariables.read(i)).forEach((k,v) -> say(s,k+": "+v)))));
        root.then(Commands.literal("cache").executes(c -> { CacheEvents.stats().forEach(v -> say(c.getSource(),v)); return 1; })
            .then(Commands.literal("clear").executes(c -> { CacheEvents.clear(); say(c.getSource(),"Configuration caches cleared."); return 1; })));
        event.getDispatcher().register(root);
    }
    private static int held(CommandContext<CommandSourceStack> c, Task task) {
        var src = c.getSource();
        try {
            ServerPlayer p = src.getPlayerOrException();
            ItemStack stack = p.getMainHandItem();
            if (stack.isEmpty()) { src.sendFailure(Component.literal("Hold a test item in your main hand.")); return 0; }
            task.run(src,p,stack.copy());
            return 1;
        } catch (Exception ex) { src.sendFailure(Component.literal("Better datapacks: " + shorten(String.valueOf(ex.getMessage()),240))); return 0; }
    }
    private static void say(CommandSourceStack src, String text) { src.sendSuccess(() -> Component.literal(text),false); }
    private static String shorten(String s,int limit) { return s.length() <= limit ? s : s.substring(0,limit)+"..."; }
    private static MutableComponent copy(String label, String value) {
        return Component.literal(label).withStyle(s -> s.withColor(ChatFormatting.AQUA)
            .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD,value))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,Component.literal("Click to copy"))));
    }
    private static void send(CommandSourceStack src, Component text) { src.sendSuccess(() -> text,false); }
    private static void components(CommandSourceStack s, ServerPlayer p, ItemStack i, boolean expand) {
        var ids = new TreeSet<String>();
        for (var type : i.getComponents().keySet()) {
            var id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
            if (id != null) ids.add(id.toString());
        }
        say(s,"Components on "+BuiltInRegistries.ITEM.getKey(i.getItem())+": "+ids.size());
        int[] budget = {MAX_LINES};
        for (String id : ids) {
            if (budget[0]-- <= 0) break;
            send(s,copy(id,id));
            if (expand) {
                try {
                    Tag t = ComponentReader.read(i,id,null,p);
                    if (t == null) say(s,"  Not serializable or missing");
                    else tree(s,t,"",0,budget);
                } catch (RuntimeException ex) { say(s,"  Unavailable: "+shorten(String.valueOf(ex.getMessage()),120)); }
            }
        }
        if (budget[0]<=0) say(s,"Output limited to "+MAX_LINES+" entries. Use read for a specific component/path.");
    }
    private static void tree(CommandSourceStack s, Tag t, String path, int depth, int[] budget) {
        if (budget[0]--<=0) return;
        if (depth<8 && t instanceof CompoundTag compound && !compound.getAllKeys().isEmpty()) {
            for (String k : new TreeSet<>(compound.getAllKeys())) {
                if (budget[0]<=0) break;
                String segment = k.matches("[A-Za-z0-9_:-]+") ? (path.isEmpty()?k:"."+k) : k.contains("\"") ? "['"+k+"']" : "[\""+k+"\"]";
                tree(s,compound.get(k),path+segment,depth+1,budget);
            }
        } else if (depth<8 && t instanceof CollectionTag<?> list && list.size()>0) {
            for (int n=0;n<list.size() && budget[0]>0;n++) tree(s,list.get(n),path+"["+n+"]",depth+1,budget);
        } else {
            String value=t.toString();
            send(s,Component.literal("  ").append(copy(path.isEmpty()?"(root)":path,path)).append(Component.literal(" = ")).append(copy(shorten(value,180),shorten(value,8192))));
        }
    }
    private static void read(CommandSourceStack s, ServerPlayer p, ItemStack i, String id, String path) {
        Tag t=NBTPathReader.read(ComponentReader.read(i,id,null,p),path);
        if (t==null) { say(s,"Component or path missing: "+id+" / "+path); return; }
        send(s,copy(id,id).append(Component.literal(" / ")).append(copy(path.isEmpty()?"(root)":path,path)));
        String value=t.toString();
        send(s,copy(shorten(value,500),shorten(value,8192)));
        if (value.length()>8192) say(s,"Value truncated for chat and clipboard.");
        int[] budget={MAX_LINES};
        if (t instanceof CompoundTag || t instanceof CollectionTag<?>) tree(s,t,path,0,budget);
    }
    private static void evaluate(CommandSourceStack s, ServerPlayer p, ItemStack i, String expr, Tag t) {
        var v=new ListFunctions.Context(ItemVariables.read(i));
        int base=SBDataMaps.getOrDefault(i,SBDataMaps.SELLING_BIN_VALUE,SBDataMaps.ItemValue.EMPTY).baseValue();
        v.put("base_value",(double)base); v.put("current_value",(double)base);
        if (t!=null) {
            v.put("value_exists",1d);
            if (t instanceof NumericTag n) v.put("value",n.getAsDouble());
            Integer len=NBTPathReader.length(t); if (len!=null) v.put("length",len.doubleValue());
            if (t instanceof CollectionTag<?> list) {
                if (list.size()>4096) throw new IllegalArgumentException("List exceeds 4096 entries");
                List<Object> values=new ArrayList<>();
                for (Tag entry:list) {
                    if (entry instanceof NumericTag n) values.add(n.getAsNumber());
                    else if (entry instanceof StringTag st) values.add(st.getAsString());
                    else values.add(entry.copy());
                }
                v.putList("value",values);
            }
        }
        double result;
        try { result=MathEvaluator.evaluate(expr,v); }
        catch (IllegalArgumentException ex) { result=MathEvaluator.evaluateCondition(expr,v)?1:0; }
        say(s,"Evaluation (current_value = base price): "+result);
    }
    private static void price(CommandSourceStack s, ServerPlayer p, ItemStack i, boolean validate) {
        var data=SBDataMaps.getOrDefault(i,SBDataMaps.SELLING_BIN_VALUE,SBDataMaps.ItemValue.EMPTY);
        var processors=Currency.getProcessors(i,null,p);
        say(s,(validate?"Runtime check":"Price breakdown")+" (held item/player, no bin context)");
        say(s,"Base per item: "+data.baseValue()+"; processors: "+processors.size());
        boolean allowed=true; int errors=0, n=0, configErrors=0;
        for (var proc:processors) {
            n++;
            String id=proc.getRegistryHolderOrThrow().getId().toString();
            if (validate && proc instanceof DescribedProcessor described) {
                try {
                    for (String issue : described.configurationErrors()) {
                        configErrors++; say(s,"#"+n+" "+id+" config: "+shorten(issue,240));
                    }
                } catch (RuntimeException ex) { configErrors++; say(s,"#"+n+" configuration check failed: "+shorten(String.valueOf(ex.getMessage()),240)); }
            }
            try {
                boolean ok=proc.canSell(i,null,p); allowed &= ok;
                send(s,copy("#"+n+" "+id,id).append(Component.literal(ok?" — allowed":" — rejected").withStyle(ok?ChatFormatting.GREEN:ChatFormatting.RED)));
                if (validate && proc.getClass().getSimpleName().equals("EmptyProcessor")) say(s,"  Empty processor: may be intentional or an unresolved ID.");
            } catch (RuntimeException ex) { errors++; allowed=false; say(s,"#"+n+" "+id+": error: "+shorten(String.valueOf(ex.getMessage()),160)); }
        }
        if (allowed) {
            int current=data.baseValue(); n=0;
            for (var proc:processors) {
                n++;
                try {
                    int adjustment=proc.addValue(data.baseValue(),current,i,null,p);
                    int before=current; current+=adjustment;
                    say(s,"#"+n+": "+before+" + ("+adjustment+") = "+current);
                } catch (RuntimeException ex) { errors++; say(s,"#"+n+" pricing error: "+shorten(String.valueOf(ex.getMessage()),160)); break; }
            }
            if (errors==0) {
                double multiplier=SBConfig.SELLING_BIN_MULTIPLIER.get();
                int finalPrice=(int)(current*multiplier);
                say(s,"Subtotal: "+current+"; global multiplier: "+multiplier);
                say(s,"Final per item: "+finalPrice+"; stack estimate: "+((long)finalPrice*i.getCount()));
                if (finalPrice<=0) say(s,"Nonpositive price: not eligible for placement in bin.");
            }
        } else say(s,"Sale rejected; price adjustments not evaluated (Selling Bin returns 0).");
        if (validate) say(s,"Validation complete: "+configErrors+" configuration issues, "+errors+" thrown runtime errors. Loaded rules only; check latest.log for decode errors and handled warnings.");
    }
    private static void effects(CommandSourceStack s, ItemStack i) {
        int n=0;
        var potion=i.get(DataComponents.POTION_CONTENTS);
        if (potion!=null) for (var e:potion.getAllEffects()) { effect(s,e,1); n++; }
        var stew=i.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
        if (stew!=null) for (var e:stew.effects()) { effect(s,e.createEffectInstance(),1); n++; }
        var food=i.get(DataComponents.FOOD);
        if (food!=null) for (var e:food.effects()) { effect(s,e.effect(),e.probability()); n++; }
        if (n==0) say(s,"No standard stored effects found.");
    }
    private static void effect(CommandSourceStack s,MobEffectInstance e,double probability) {
        String id=BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect().value()).toString();
        send(s,copy(id,id).append(Component.literal(" | level "+(e.getAmplifier()+1)+" | "+(e.getDuration()==-1?"infinite":e.getDuration()+" ticks / "+e.getDuration()/20.0+" s")+" | chance "+probability)));
    }
    private static void enchantments(CommandSourceStack s,ItemStack i) {
        Map<String,Integer> levels=new TreeMap<>();
        for (var component:List.of(DataComponents.ENCHANTMENTS,DataComponents.STORED_ENCHANTMENTS))
            for (var e:i.getOrDefault(component,ItemEnchantments.EMPTY).entrySet())
                e.getKey().unwrapKey().ifPresent(k->levels.merge(k.location().toString(),e.getIntValue(),Math::max));
        if (levels.isEmpty()) say(s,"No applied or stored enchantments.");
        levels.forEach((id,level)->send(s,copy(id,id).append(Component.literal(" | level "+level))));
    }
}
