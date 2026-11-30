package com.noctuai.loadbalancer.exceptions

import com.noctuai.commons.exception.GenericException

class NoVPABoxAvailableException(message: String = "No VPA Box available") : GenericException(message)

class VPABoxAlreadyExistsException(message: String = "VPA Box already exists") : GenericException(message)

class VPABoxNotFoundException(message: String = "VPA Box not found") : GenericException(message)
