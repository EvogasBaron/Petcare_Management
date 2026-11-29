const { HttpError } = require('../utils/httpError');

/**
 * Kiểm tra dữ liệu đầu vào bằng zod.
 * validate(schema)          → kiểm tra req.body
 * validate(schema, 'query') → kiểm tra req.query
 * Dữ liệu đã chuẩn hóa được gắn vào req.valid[source].
 */
function validate(schema, source = 'body') {
  return (req, _res, next) => {
    const result = schema.safeParse(req[source] ?? {});
    if (!result.success) {
      const details = result.error.issues.map((i) => ({
        field: i.path.join('.'),
        message: i.message,
      }));
      throw new HttpError(400, 'Dữ liệu không hợp lệ', details);
    }
    req.valid = { ...(req.valid || {}), [source]: result.data };
    next();
  };
}

module.exports = { validate };
