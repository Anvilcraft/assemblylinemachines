package me.haydenb.assemblylinemachines.registry.config;

import java.lang.reflect.Field;
import java.util.Optional;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import me.haydenb.assemblylinemachines.AssemblyLineMachines;
import me.haydenb.assemblylinemachines.registry.config.ALMConfig.Common;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.util.Lazy;

public class ConfigCondition implements ICondition {

    public static final MapCodec<ConfigCondition> CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(
            Codec.STRING.fieldOf("config_option").forGetter(c -> c.configOption),
            Codec.BOOL.optionalFieldOf("enabled_on", true).forGetter(c -> c.enableOn)
        ).apply(instance, ConfigCondition::new)
    );

    private final String configOption;

    private final boolean enableOn;

    private final Lazy<Optional<Boolean>> fieldResult;

    public ConfigCondition(String configOption, boolean enableOn) {
        this.configOption = configOption;
        this.enableOn = enableOn;
        this.fieldResult = Lazy.of(() -> {
            try {
                Field field = Common.class.getDeclaredField(configOption);
                field.setAccessible(true);
                Object obj = field.get(ALMConfig.getCommonConfig());
                return Optional.of(((BooleanValue) obj).get());
            } catch (Exception e) {
                e.printStackTrace();
                return Optional.empty();
            }
        });
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }

    @Override
    public boolean test(IContext context) {
        return fieldResult.get().map(v -> v == enableOn).orElse(false);
    }
}
