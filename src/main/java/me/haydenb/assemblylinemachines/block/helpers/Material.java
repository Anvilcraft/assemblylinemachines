package me.haydenb.assemblylinemachines.block.helpers;

import java.util.Optional;
import java.util.function.Function;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.state.BlockBehaviour;

public enum Material {
    METAL(MapColor.METAL),
    STONE(MapColor.STONE, NoteBlockInstrument.BASEDRUM),
    WOOD(MapColor.WOOD, NoteBlockInstrument.BASS) {
        @Override
        protected Block.Properties additionalModifiers(Block.Properties props) {
            return props.ignitedByLava();
        }
    },
    PLANT(MapColor.PLANT) {
        @Override
        protected Block.Properties additionalModifiers(Block.Properties props) {
            return props.pushReaction(PushReaction.DESTROY);
        }
    },
    REPLACEABLE_PLANT(MapColor.PLANT) {
        @Override
        protected Block.Properties additionalModifiers(Block.Properties props) {
            return props.pushReaction(PushReaction.DESTROY).replaceable().ignitedByLava();
        }
    },
    DIRT(MapColor.DIRT),
    WATER(MapColor.WATER) {
        @Override
        protected Block.Properties additionalModifiers(Block.Properties props) {
            return props.pushReaction(PushReaction.DESTROY).replaceable().liquid();
        }
    },
    FIRE(MapColor.FIRE) {
        @Override
        protected Block.Properties additionalModifiers(Block.Properties props) {
            return props.pushReaction(PushReaction.DESTROY).replaceable();
        }
    },
    GLASS(MapColor.NONE, NoteBlockInstrument.HAT),
    LEAVES(MapColor.PLANT) {
        @Override
        protected Block.Properties additionalModifiers(Block.Properties props) {
            return props.pushReaction(PushReaction.DESTROY).ignitedByLava();
        }
    },
    CLAY(MapColor.CLAY),
    CACTUS(MapColor.PLANT) {
        @Override
        protected Block.Properties additionalModifiers(Block.Properties props) {
            return props.pushReaction(PushReaction.DESTROY);
        }
    },
    SAND(MapColor.SAND, NoteBlockInstrument.SNARE),
    LAVA(MapColor.FIRE) {
        @Override
        protected Block.Properties additionalModifiers(Block.Properties props) {
            return props.pushReaction(PushReaction.DESTROY).replaceable().liquid();
        }
    };

    private Optional<MapColor> mapColor;
    private Optional<NoteBlockInstrument> instrument;

    private Material(MapColor mapColor) {
        this.mapColor = Optional.ofNullable(mapColor);
        this.instrument = Optional.empty();
    }

    private Material(MapColor mapColor, NoteBlockInstrument instrument) {
        this.mapColor = Optional.ofNullable(mapColor);
        this.instrument = Optional.ofNullable(instrument);
    }

    public Block.Properties createBlockProperties() {
        Function<Block.Properties, Block.Properties> modifier = (p) -> p;
        modifier = modifier.andThen((p) -> this.mapColor.map(m -> p.mapColor(m)).orElse(p));
        modifier = modifier.andThen((p) -> this.instrument.map(i -> p.instrument(i)).orElse(p));
        modifier = modifier.andThen(this::additionalModifiers);
        return modifier.apply(BlockBehaviour.Properties.of());
    }

    protected Block.Properties additionalModifiers(Block.Properties props) {
        return props;
    }

}
