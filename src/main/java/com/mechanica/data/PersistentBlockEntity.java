package com.mechanica.data;

import com.mechanica.Mechanica;
import com.mechanica.data.migration.MigrationChain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Base de block entities do Mechanica com persistencia versionada e segura.
 *
 * <p>Politica de seguranca: se os dados armazenados forem corrompidos, invalidos ou de uma versao
 * MAIS NOVA, a block entity NAO os interpreta e NAO os destroi: guarda uma copia bruta e a regrava
 * intacta ao salvar. A entidade fica em estado padrao e deve recusar operar enquanto
 * {@link #hasUnreadableData()} for verdadeiro. O que ja tinha sido lido antes do erro e descartado da memoria: continua na copia,
 * e entrega-lo ao jogador o duplicaria. Assim nada e perdido por downgrade ou erro de leitura.
 *
 * <p>Regras de persistencia do projeto: o ESTADO pertence a block entity (ou, no futuro, a dados
 * de nivel para estruturas moveis); redes (mecanicas, eletricas, termicas) sao RECONSTRUIDAS a partir
 * da topologia ao carregar e nao sao serializadas separadamente.
 */
public abstract class PersistentBlockEntity extends BlockEntity {
    private CompoundTag preservedRaw;
    private Owner owner;

    protected PersistentBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Cadeia de migracao (deve ser um campo estatico do subtipo, nao recriada a cada chamada). */
    protected abstract MigrationChain<CompoundTag> migrationChain();

    /** Escreve o estado (a versao e gravada pela base). */
    protected abstract void writeData(CompoundTag tag, HolderLookup.Provider registries);

    /** Le o estado ja migrado para a versao atual; deve validar tudo e lancar em caso de dado invalido. */
    protected abstract void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException;

    /** Verdadeiro se os dados armazenados nao puderam ser lidos (e estao sendo preservados). */
    public final boolean hasUnreadableData() {
        return preservedRaw != null;
    }

    /** Quem colocou o bloco, ou nulo. So o servidor sabe. */
    public final Owner owner() {
        return owner;
    }

    public final void setOwner(Owner value) {
        owner = value;
        setChanged();
    }

    /**
     * Marca para salvar sem avisar os vizinhos. Para o que muda a cada tick (temperatura, progresso) e nao aparece num comparador;
     * quando o conteudo muda, usar {@link #setChanged}.
     */
    public final void saveLater() {
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    /** Dados para os clientes: os mesmos salvos, sem o dono. */
    protected final CompoundTag clientData(HolderLookup.Provider registries) {
        return Owner.strip(saveWithoutMetadata(registries));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (preservedRaw != null) {
            tag.merge(preservedRaw);
            writeOwner(tag);
            return;
        }
        writeOwner(tag);
        tag.putInt(NbtKeys.DATA_VERSION, migrationChain().currentVersion());
        writeData(tag, registries);
    }

    /** A leitura parou no meio. Itens ja lidos existiriam aqui e na copia preservada. */
    private void discardPartial() {
        if (this instanceof Clearable contents) {
            try {
                contents.clearContent();
            } catch (RuntimeException e) {
                Mechanica.LOGGER.error("[mechanica] Falha ao limpar {}", getBlockPos(), e);
            }
        }
    }

    private void writeOwner(CompoundTag tag) {
        if (owner != null) {
            owner.write(tag);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        preservedRaw = null;
        owner = Owner.read(tag);
        if (!tag.contains(NbtKeys.DATA_VERSION, Tag.TAG_INT)) {
            return; // sem dados do Mechanica: estado inicial
        }
        MigrationChain<CompoundTag> chain = migrationChain();
        int stored = tag.getInt(NbtKeys.DATA_VERSION);
        try {
            switch (VersionCheck.classify(stored, chain.currentVersion())) {
                case CURRENT -> readData(tag, registries);
                case OLDER -> readData(chain.migrate(tag.copy(), stored), registries);
                case NEWER -> throw new DataCorruptionException("Dados de versao mais nova (" + stored
                        + " > " + chain.currentVersion() + "); preservados sem alteracao");
                case INVALID -> throw new DataCorruptionException("Versao de dados invalida: " + stored);
            }
        } catch (DataCorruptionException | RuntimeException e) {
            preservedRaw = tag.copy();
            Mechanica.LOGGER.error("[mechanica] Dados ilegiveis em {} ({}); preservados sem alteracao",
                    getBlockPos(), getClass().getSimpleName(), e);
            discardPartial();
        }
    }
}
