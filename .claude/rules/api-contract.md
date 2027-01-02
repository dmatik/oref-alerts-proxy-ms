# What users depend on

Home Assistant configurations in the wild, copied from the README, read these directly. Changing any of them is a breaking change: get the user's agreement first, and update the README in the same change.

- Paths `/current` and `/history`, and container port 9001.
- `/current` fields: `alert` (boolean), `current.id`, `cat`, `title`, `data` (list of strings), `desc`.
- `/history` fields: `history[]` with `alertDate`, `title`, `data` (string), `category` (integer).
- Hebrew text is passed through unchanged as UTF-8. Users match area names exactly.
- Environment variables in the README: `CURRENT_ALERT_TEST_MODE`, `CURRENT_ALERT_TEST_MODE_LOC`, `HISTORY_TEST_MODE`, `OREF_URL_CURRENT`, `OREF_URL_HISTORY`, `LOGGING_LEVEL_COM_DMATIK_OREFALERTS_SERVICE`. The last one means moving classes out of the `service` package breaks users' logging settings.

What Oref needs from us:

- The `User-Agent`, `referer` and `X-Requested-With` headers on every upstream call. Integration tests repeat their literal values, so update those together.
- Tolerance for its responses: a BOM, control characters, and content types other than JSON.
