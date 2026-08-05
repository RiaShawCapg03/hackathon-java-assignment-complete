# Questions

Here are 2 questions related to the codebase. There's no right or wrong answer - we want to understand your reasoning.

## Question 1: API Specification Approaches

When it comes to API spec and endpoints handlers, we have an Open API yaml file for the `Warehouse` API from which we generate code, but for the other endpoints - `Product` and `Store` - we just coded everything directly.

What are your thoughts on the pros and cons of each approach? Which would you choose and why?

**Answer:**
```txt
Both approaches work. They fail differently, and that's what decides it for me.

Spec-first gives you a contract the compiler enforces. Change the YAML and
WarehouseResourceImpl stops compiling until it matches again, so a breaking change shows
up as a diff someone reviews instead of a surprise for whoever is consuming the API.

What you pay is a mapping layer. There are two Warehouse types here, mapped by hand, and
that mapper is already losing things: it never sets id, and the schema has no createdAt,
so GET /warehouse returns less than the domain actually knows. Adding an endpoint also
means editing the YAML and regenerating before you can write a line of implementation.

Hand-writing is quicker and gives you full control of the response, but nothing holds the
contract still. Store is a PanacheEntity serialised straight onto the wire, so a schema
change is silently an API change. And patch() ended up doing the opposite of PATCH — it
checks the stored entity's fields instead of the incoming ones — with no spec and no test
to catch it.

I'd go spec-first anywhere there's a consumer outside the team, and use MapStruct so the
mapping can't quietly drop fields. What I wouldn't do is keep both styles in one codebase,
which is where this one is now: two ways of handling errors, two ways of setting a status
code, and no shared convention to lean on.
```

---

## Question 2: Testing Strategy

Given the need to balance thorough testing with time and resource constraints, how would you prioritize tests for this project?

Which types of tests (unit, integration, parameterized, etc.) would you focus on, and how would you ensure test coverage remains effective over time?

**Answer:**
```txt
I'd spend the budget where the bugs actually turned out to be, which wasn't where the
coverage number pointed.

The validation rules in the use cases are the cheapest thing to test. They only depend on
ports, so they need fakes, not a container — yet the existing tests boot Quarkus and hit
H2, and CreateWarehouseUseCaseTest is an empty class. Those rules are a table (capacity
over the location max, stock over capacity, unknown location, already archived), so they
belong in parameterized tests. I did exactly this for the search parameters: 23 cases,
plain JUnit, 0.07 seconds.

Both real bugs, though, were at the boundaries rather than in the domain — a bulk JPQL
update that bypassed @Version and lost concurrent writes, and a legacy sync that fired
before the transaction committed. No unit test sees either; you need real transactions.
That's where the slower tests earn their keep. Then a thin end-to-end layer on real
Postgres, because H2 hides things: a timezone value the Postgres driver sends broke dev
mode entirely and no test in the suite could have caught it.

Concurrency tests are worth having but easy to get wrong. The ones here were failing
because the worker threads had no transaction or request context at all, so every counter
read zero — nothing to do with concurrency. A red concurrency test needs diagnosing before
it gets "fixed".

On keeping it honest over time: coverage is a diagnostic, not a target. In this repo it's
wrong in both directions — the use-case package is at 100% while the lost update lived a
layer below it, and the REST adapter reads 0% even though an integration test exercises it
(separate JVM, so the agent never sees it). I'd watch branch coverage over line coverage,
ratchet on new code rather than chase a global number, and use mutation testing on the
domain package to check the assertions actually assert something.

The bigger risk is tests that don't run at all. Failsafe was wired only under the native
profile, so ten tests were silently skipped and the build still went green. That's a
worse hole than any percentage, and no coverage report will show it to you.
```