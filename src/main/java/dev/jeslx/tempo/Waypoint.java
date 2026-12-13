package dev.jeslx.tempo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/** Server-owned data, one atomic file per world and player. Never store health or items. */
record Waypoint(String dimension, Vec3 position, float yaw, float pitch, long availableAt) {
    static final long COOLDOWN_MS = 300_000L;

    static Waypoint read(Path path) throws IOException {
        if (Files.notExists(path)) return null;
        var fields = Files.readAllLines(path);
        if (fields.size() != 7) throw new IOException("Formato inválido");
        var pos = new Vec3(Double.parseDouble(fields.get(1)), Double.parseDouble(fields.get(2)),
                Double.parseDouble(fields.get(3)));
        float yaw = Float.parseFloat(fields.get(4)), pitch = Float.parseFloat(fields.get(5));
        if (!Double.isFinite(pos.lengthSqr()) || !Float.isFinite(yaw) || !Float.isFinite(pitch)
                || Math.abs(pos.x) > 30000000 || Math.abs(pos.z) > 30000000 || Math.abs(pos.y) > 30000000)
            throw new IOException("Coordenadas inválidas");
        return new Waypoint(fields.getFirst(), pos, yaw, pitch, Long.parseLong(fields.get(6)));
    }

    void save(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Path tmp = Files.createTempFile(path.getParent(), "point-", ".tmp");
        try {
            Files.write(tmp, java.util.List.of(dimension, "" + position.x, "" + position.y, "" + position.z,
                    "" + yaw, "" + pitch, "" + availableAt));
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    String status(long now) {
        long seconds = Math.max(0, availableAt - now + 999) / 1000;
        return seconds == 0 ? "Ponto disponível" :
                String.format(Locale.ROOT, "Recarga %d:%02d", seconds / 60, seconds % 60);
    }

    static int use(ServerPlayer p, String action, long now) {
        var level = (ServerLevel) p.level();
        if (p.isCreative() || p.isSpectator() || !p.isAlive() || p.isRemoved() || p.isSleeping())
            return fail(p, "Ponto indisponível neste estado.");
        Path path = level.getServer().getWorldPath(LevelResource.ROOT).resolve("tempo/points")
                .resolve(p.getUUID() + ".txt");
        String dimension = level.dimension().toString();
        try {
            var old = read(path);
            if (action.equals("marcar")) {
                var m = Moment.capture(p, null);
                if (!m.safe(level, p)) return fail(p, "Fique em chão firme e seguro para marcar.");
                var mark = new Waypoint(dimension, m.position(), m.yaw(), m.pitch(), old == null ? 0 : old.availableAt);
                mark.save(path);
                Tempo.effect(level, m.position());
                Tempo.message(p, "Ponto marcado • " + p.blockPosition().toShortString() + " | " + mark.status(now));
                return 1;
            }
            if (old == null) return fail(p, "Marque um ponto com /voltar marcar.");
            boolean same = dimension.equals(old.dimension);
            var pos = BlockPos.containing(old.position);
            if (action.equals("status")) {
                Tempo.message(p, (same ? pos.toShortString() : "Outra dimensão") + " | " + old.status(now));
                return 1;
            }
            if (!same) return fail(p, "Volte à dimensão do ponto marcado.");
            if (now < old.availableAt) return fail(p, old.status(now));
            if (!level.getWorldBorder().isWithinBounds(pos)) return fail(p, "Ponto fora da borda.");
            // A remote waypoint may be unloaded. Fetch only chunks touched by the standing body.
            var box = p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(old.position);
            for (int x = (int)Math.floor(box.minX) >> 4; x <= (int)Math.floor(box.maxX) >> 4; x++)
                for (int z = (int)Math.floor(box.minZ) >> 4; z <= (int)Math.floor(box.maxZ) >> 4; z++)
                    level.getChunk(x, z);
            if (!Moment.safeAt(level, p, old.position)) return fail(p, "Ponto bloqueado ou sem apoio.");
            // Persist before teleporting. I/O failures cannot grant unlimited returns.
            new Waypoint(dimension, old.position, old.yaw, old.pitch, now + COOLDOWN_MS).save(path);
            var from = p.position();
            Moment.move(p, old.position, old.yaw, old.pitch, Vec3.ZERO);
            Tempo.forget(p);
            Tempo.effect(level, from);
            Tempo.effect(level, old.position);
            Tempo.message(p, "Retorno ao ponto • Recarga de 5 min");
            return 1;
        } catch (IOException | NumberFormatException ex) {
            return fail(p, "Erro ao ler ou salvar o ponto neste mundo.");
        }
    }

    private static int fail(ServerPlayer player, String text) {
        Tempo.message(player, text);
        return 0;
    }
}
