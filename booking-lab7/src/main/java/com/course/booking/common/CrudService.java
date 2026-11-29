package com.course.booking.common;

import java.util.List;

/**
 * Спільна логіка CRUD-сервісів. Конкретні сервіси задають лише правила своєї предметної області:
 * валідацію полів, перевірку зв'язків/унікальності, злиття для PATCH та умови видалення.
 */
public abstract class CrudService<T extends BaseEntity> {

    private final InMemoryRepository<T> repository;
    private final String entityName;

    protected CrudService(InMemoryRepository<T> repository, String entityName) {
        this.repository = repository;
        this.entityName = entityName;
    }

    public List<T> findAll() {
        return repository.findAll();
    }

    public T findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException(entityName + " not found with id: " + id));
    }

    /** POST */
    public T create(T entity) {
        entity.setId(null);
        applyDefaults(entity);
        validate(entity);
        checkConstraints(entity);
        return repository.save(entity);
    }

    /** PUT — повна заміна всіх полів. */
    public T replace(Long id, T entity) {
        findById(id);
        entity.setId(id);
        applyDefaults(entity);
        validate(entity);
        checkConstraints(entity);
        return repository.save(entity);
    }

    /** PATCH — змінюються лише передані (не-null) поля. Збережений об'єкт не мутується до успішної перевірки. */
    public T patch(Long id, T patch) {
        T merged = merge(findById(id), patch);
        merged.setId(id);
        validate(merged);
        checkConstraints(merged);
        return repository.save(merged);
    }

    /** DELETE */
    public void delete(Long id) {
        findById(id);
        checkCanDelete(id);
        repository.deleteById(id);
    }

    /** Значення за замовчуванням (наприклад, статус нового бронювання). */
    protected void applyDefaults(T entity) {
    }

    /** Перевірка обов'язкових полів і форматів → IllegalArgumentException (400). */
    protected abstract void validate(T entity);

    /** Перевірка посилань на інші сутності та унікальності → NotFoundException (404) / ConflictException (409). */
    protected void checkConstraints(T entity) {
    }

    /** Нова сутність: значення з patch там, де воно задане, інакше — з existing. */
    protected abstract T merge(T existing, T patch);

    /** Заборона видалення, якщо на сутність є посилання → ConflictException (409). */
    protected void checkCanDelete(Long id) {
    }

    protected static <V> V orElse(V patchValue, V existingValue) {
        return patchValue != null ? patchValue : existingValue;
    }

    protected static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }

    protected static void requireNotNull(Object value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " must not be null");
        }
    }
}
