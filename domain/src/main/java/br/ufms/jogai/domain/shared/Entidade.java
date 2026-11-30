package br.ufms.jogai.domain.shared;

import java.io.Serializable;
import java.util.Objects;

/** Base class for domain entities identified by a stable ID. */
public class Entidade<ID extends Serializable> {

    protected final ID id;

    protected Entidade(ID id) {
        this.id = Objects.requireNonNull(id, "O id não pode ser nulo");
    }

    public ID getId() {
        return id;
    }

    @Override
    public final boolean equals(Object o) {
        return this == o || (o != null && getClass() == o.getClass()
                && id.equals(((Entidade<?>) o).id));
    }

    @Override
    public final int hashCode() {
        return 31 * getClass().hashCode() + id.hashCode();
    }
}
