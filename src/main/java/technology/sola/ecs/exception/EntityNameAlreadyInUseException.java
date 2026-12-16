package technology.sola.ecs.exception;

import org.jspecify.annotations.NullMarked;
import technology.sola.ecs.Entity;

import java.io.Serial;

/**
 * Exception thrown when an {@link Entity} is given a name that another {@code Entity} in the same World already has.
 * Names must be unique within a World.
 */
@NullMarked
public class EntityNameAlreadyInUseException extends RuntimeException {
  @Serial
  private static final long serialVersionUID = 3184467021955409312L;

  /**
   * Creates a new instance of this exception.
   *
   * @param name             the name that is already in use
   * @param uniqueIdOfOwner  the unique id of the {@link Entity} that already has the name
   * @param uniqueIdOfTarget the unique id of the {@code Entity} the name was being given to
   */
  public EntityNameAlreadyInUseException(String name, String uniqueIdOfOwner, String uniqueIdOfTarget) {
    super(
      "Entity name [" + name + "] is already used by Entity [" + uniqueIdOfOwner
        + "] so it cannot be given to Entity [" + uniqueIdOfTarget + "]"
    );
  }
}
