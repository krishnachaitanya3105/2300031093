const axios = require('axios');

/**
 * Creates an Express middleware for logging requests to the AffordMed evaluation service.
 * @param {Object} options Configuration options
 * @param {string} options.apiUrl The URL of the external logging API
 * @param {string} options.token The bearer token for authentication
 */
function createLoggerMiddleware(options) {
    const { apiUrl, token } = options;

    if (!apiUrl || !token) {
        throw new Error('apiUrl and token are required for logger middleware');
    }

    return async (req, res, next) => {
        const startTime = Date.now();
        
        // Let the request process
        res.on('finish', async () => {
            const duration = Date.now() - startTime;
            
            const logData = {
                stack: 'backend',
                level: res.statusCode >= 400 ? 'ERROR' : 'INFO',
                packageName: 'logging_middleware',
                message: `${req.method} ${req.originalUrl} completed with status ${res.statusCode} in ${duration}ms`,
                timestamp: new Date().toISOString()
            };

            try {
                await axios.post(apiUrl, logData, {
                    headers: {
                        'Authorization': token,
                        'Content-Type': 'application/json'
                    },
                    timeout: 5000
                });
            } catch (error) {
                console.error(`[LoggerMiddleware] Failed to send log to external API: ${error.message}`);
            }
        });

        next();
    };
}

module.exports = createLoggerMiddleware;
