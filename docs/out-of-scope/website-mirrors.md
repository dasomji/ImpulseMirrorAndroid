# Website mirrors

iOS mirrors websites through a Safari extension. Android browsers have no shared extension API, and reading the URL bar through accessibility would mean `canRetrieveWindowContent`, which the app deliberately doesn't request (docs/adr/0001-interception-mechanism.md). Not in v0.1; revisit only with a design that keeps the service blind to screen content.
