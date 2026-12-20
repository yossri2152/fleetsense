import os

import jwt
from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

ISSUER = os.getenv("KEYCLOAK_ISSUER", "http://localhost:8180/realms/fleetsense")
JWKS_URL = f"{ISSUER}/protocol/openid-connect/certs"
ALLOWED_ROLES = {"MANAGER", "ADMIN"}

_bearer = HTTPBearer(auto_error=False)
_jwks = jwt.PyJWKClient(JWKS_URL, cache_keys=True)


def current_user(cred: HTTPAuthorizationCredentials | None = Depends(_bearer)) -> dict:
    if cred is None:
        raise HTTPException(status_code=401, detail="Jeton manquant")
    try:
        key = _jwks.get_signing_key_from_jwt(cred.credentials).key
        claims = jwt.decode(
            cred.credentials,
            key,
            algorithms=["RS256"],
            issuer=ISSUER,
            options={"verify_aud": False},
        )
    except Exception:
        raise HTTPException(status_code=401, detail="Jeton invalide")
    roles = set(claims.get("realm_access", {}).get("roles", []))
    if not roles & ALLOWED_ROLES:
        raise HTTPException(status_code=403, detail="Role insuffisant")
    return claims