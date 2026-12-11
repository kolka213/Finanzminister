package de.schwabe.finanzminister.user;

import de.schwabe.finanzminister.common.BadRequestMessageException;
import de.schwabe.finanzminister.common.ConflictException;
import de.schwabe.finanzminister.common.ErrorCode;
import de.schwabe.finanzminister.common.ResourceNotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class UserService {

    static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final CurrentUser currentUser;
    private final PasswordHasher passwordHasher;

    public UserService(final UserRepository userRepository, final CurrentUser currentUser,
            final PasswordHasher passwordHasher) {
        this.userRepository = userRepository;
        this.currentUser = currentUser;
        this.passwordHasher = passwordHasher;
    }

    public UserDto me() {
        return UserDto.from(this.currentUser.get());
    }

    public List<UserDto> listAll() {
        return this.userRepository.listSorted().stream().map(UserDto::from).toList();
    }

    @Transactional
    public UserDto create(final CreateUserRequest request) {
        final String username = request.username().strip();
        this.userRepository.findByUsername(username).ifPresent(existing -> {
            throw new ConflictException(ErrorCode.USERNAME_EXISTS);
        });
        final User user = new User(username, this.passwordHasher.hash(request.password()),
                request.admin() ? Role.ADMIN : Role.USER);
        this.userRepository.persist(user);
        return UserDto.from(user);
    }

    @Transactional
    public void changeOwnPassword(final ChangePasswordRequest request) {
        final User user = this.userRepository.findByIdOptional(this.currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND));
        user.passwordHash()
                .filter(hash -> this.passwordHasher.matches(request.currentPassword(), hash))
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.WRONG_PASSWORD));
        user.setPasswordHash(this.passwordHasher.hash(request.newPassword()));
    }

    @Transactional
    public void setPassword(final long id, final SetPasswordRequest request) {
        final User user = this.userRepository.findByIdOptional(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND));
        user.setPasswordHash(this.passwordHasher.hash(request.password()));
    }

    /**
     * Deletes the user with all their accounts, bookings, contracts, budgets and rules.
     * The rows are deleted in dependency order because MySQL checks foreign keys row by row.
     */
    @Transactional
    public void delete(final long id) {
        Optional.of(id)
                .filter(candidate -> candidate != this.currentUser.id())
                .orElseThrow(() -> new BadRequestMessageException(ErrorCode.USER_DELETE_SELF));
        final User user = this.userRepository.findByIdOptional(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND));
        final EntityManager em = this.userRepository.getEntityManager();
        List.of(
                "delete from Booking b where b.account.id in (select a.id from Account a where a.user.id = :user)",
                "delete from RefundLink l where l.user.id = :user",
                "delete from Contract c where c.user.id = :user",
                "delete from Budget b where b.user.id = :user",
                "delete from CategoryRule r where r.user.id = :user",
                "delete from Account a where a.user.id = :user")
                .forEach(statement -> em.createStatement(statement).setParameter("user", id).execute());
        this.userRepository.delete(user);
    }
}
