"""Small Java source helpers for the port scripts."""


def body_span(s, start):
    """Index of the first '{' at/after start and of its matching '}', skipping strings, chars and comments."""
    i = s.index("{", start)
    depth, j, n = 0, i, len(s)
    while j < n:
        c = s[j]
        if c == "/" and j + 1 < n and s[j + 1] == "/":
            j = s.index("\n", j)
            continue
        if c == "/" and j + 1 < n and s[j + 1] == "*":
            j = s.index("*/", j + 2) + 2
            continue
        if c in "\"'":
            q = c
            j += 1
            while s[j] != q:
                j += 2 if s[j] == "\\" else 1
        elif c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0:
                return i, j
        j += 1
    raise ValueError("unbalanced braces")
