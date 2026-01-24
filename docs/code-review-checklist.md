# Code Review Checklist

This checklist captures lessons learned from Epic 1 code reviews. Update it as new patterns emerge.

## Test Coverage

### Edge Cases
- [ ] Null inputs handled (or documented as precondition)
- [ ] Empty collections handled
- [ ] Boundary values tested (0, 1, max)
- [ ] Invalid/malformed input tested
- [ ] File not found scenarios covered

### Test Quality
- [ ] No `System.out.println` in test code - use assertions or logging
- [ ] Use `Assumptions.assumeTrue()` instead of silent return when skipping tests conditionally
- [ ] Tests are independent and repeatable
- [ ] Test names describe the scenario being tested

## Documentation

### Thread Safety
- [ ] Thread-safety behavior documented on public classes
- [ ] If not thread-safe, documented as "not thread-safe" or "single-threaded use only"
- [ ] If thread-safe, implementation approach noted (immutable, synchronized, etc.)

### API Documentation
- [ ] Public methods have clear Javadoc
- [ ] Non-obvious parameters documented
- [ ] Return values and exceptions documented

## Code Quality

### Error Handling
- [ ] Graceful degradation for malformed inputs (don't crash the whole analysis)
- [ ] Meaningful error messages with context
- [ ] Exceptions logged at appropriate level

### Design Patterns
- [ ] Inner classes used appropriately for encapsulation (e.g., ASM visitors)
- [ ] DTOs used for serialization boundaries
- [ ] Method descriptors included in node IDs to handle overloaded methods

## Patterns from Epic 1

| Issue | Found In | Resolution |
|-------|----------|------------|
| Missing edge case tests | Stories 1.2, 1.3, 1.5, 1.6 | Add null/empty/boundary tests |
| System.out.println in tests | Stories 1.5, 1.6 | Use assertions or remove |
| Silent return instead of Assumptions | Story 1.6 | Use `Assumptions.assumeTrue()` |
| Missing thread-safety docs | Stories 1.4, 1.6 | Add class-level Javadoc |

---

*Last updated: 2026-01-24 (Epic 1 retrospective)*
