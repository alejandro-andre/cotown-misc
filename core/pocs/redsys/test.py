# #############################################
# Imports
# #############################################

from flask import Flask
import json
import base64


# #############################################
# Constants
# #############################################

MERCHANT_CURRENCY        = '978'       # Euro
MERCHANT_MERCHANTCODE    = '348032921' # Test
MERCHANT_TERMINAL        = '002'       # Terminal 1
MERCHANT_TRANSACTION_PAY = '0'         # Pago
MERCHANT_SIGNATURE       = 'sq7HjrUOBfKmC576ILgskD5srU870gJ7.'

MERCHANT_MERCHANTURL     = 'http://app.alejandrandre.com/notificacion'
MERCHANT_URLKO           = 'http://app.alejandroandre.com/ko'
MERCHANT_URLOK           = 'http://app.alejandroandre.com/ok'

data = {
 'DS_MERCHANT_CURRENCY': MERCHANT_CURRENCY,
 'DS_MERCHANT_MERCHANTCODE': MERCHANT_MERCHANTCODE,
 'DS_MERCHANT_MERCHANTURL': MERCHANT_MERCHANTURL,
 'DS_MERCHANT_TERMINAL': MERCHANT_TERMINAL,
 'DS_MERCHANT_TRANSACTIONTYPE': MERCHANT_TRANSACTION_PAY,
 'DS_MERCHANT_ORDER': '2023ABCD1234',
 'DS_MERCHANT_AMOUNT': '1000'
}


# #####################################
# URLs
# #####################################

def ok():

    print('recibido OK')
    return 'ok'

def ko():

    print('recibido KO')
    return 'ko'

def notificacion():

    print('recibido Notificacion')
    return 'notificacion'

def hi():

    print('recibido HI')
    return '¡hola!'


# #####################################
# Test
# #####################################

def test(amount, order):

    data['DS_MERCHANT_ORDER'] = str(order)
    data['DS_MERCHANT_AMOUNT'] = int(amount)
    data['DS_MERCHANT_URLOK']: MERCHANT_URLOK + str(order)
    data['DS_MERCHANT_URLKO']: MERCHANT_URLKO + str(order)
    text = json.dumps(data).replace(' ', '').replace('\n', '')
    params = base64.b64encode(json.dumps(data).encode('utf-8')).decode('utf-8')
    print(params)

    return '''
<html>
<form name="from" action="https://sis-t.redsys.es:25443/sis/realizarPago" method="POST">
<input type="hidden" name="Ds_SignatureVersion" value="HMAC_SHA256_V1"/>
<input type="hidden" name="Ds_MerchantParameters" value="{}"/>
<input type="hidden" name="Ds_Signature" value="{}"/>
<input type="submit">
</form>
</html>
'''.format(params, MERCHANT_SIGNATURE)


# #####################################
# Flask app
# #####################################

def runapp():

    app = Flask(__name__)
    app.add_url_rule('/notificacion', view_func=notificacion, methods=['GET'])
    app.add_url_rule('/ok', view_func=ok, methods=['GET'])
    app.add_url_rule('/ko', view_func=ko, methods=['GET'])
    app.add_url_rule('/hi', view_func=hi, methods=['GET'])
    app.add_url_rule('/test/<string:amount>/<string:order>', view_func=test, methods=['GET'])
    return app


# #####################################
# Main
# #####################################

if __name__ == '__main__':

    # Run app
    app = runapp()
    app.run(host='0.0.0.0', port=5000, debug=True)